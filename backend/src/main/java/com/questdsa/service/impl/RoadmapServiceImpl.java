package com.questdsa.service.impl;

import com.questdsa.dto.*;
import com.questdsa.entity.*;
import com.questdsa.exception.BadRequestException;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.*;
import com.questdsa.service.RoadmapScheduler;
import com.questdsa.service.RoadmapService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class RoadmapServiceImpl implements RoadmapService {

    private static final Logger log = LoggerFactory.getLogger(RoadmapServiceImpl.class);

    private final RoadmapRepository roadmapRepository;
    private final RoadmapDayRepository roadmapDayRepository;
    private final RoadmapTaskRepository roadmapTaskRepository;
    private final RoadmapRevisionRepository roadmapRevisionRepository;
    private final QuestionRepository questionRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final RoadmapScheduler scheduler;

    public RoadmapServiceImpl(RoadmapRepository roadmapRepository,
                              RoadmapDayRepository roadmapDayRepository,
                              RoadmapTaskRepository roadmapTaskRepository,
                              RoadmapRevisionRepository roadmapRevisionRepository,
                              QuestionRepository questionRepository,
                              UserQuestionProgressRepository progressRepository,
                              UserRepository userRepository,
                              UserSettingsRepository userSettingsRepository,
                              RoadmapScheduler scheduler) {
        this.roadmapRepository = roadmapRepository;
        this.roadmapDayRepository = roadmapDayRepository;
        this.roadmapTaskRepository = roadmapTaskRepository;
        this.roadmapRevisionRepository = roadmapRevisionRepository;
        this.questionRepository = questionRepository;
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.scheduler = scheduler;
    }

    @Override
    public RoadmapOverviewResponse createRoadmap(Long userId, CreateRoadmapRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        int duration = (request.getDurationDays() != null && request.getDurationDays() > 0)
                ? request.getDurationDays() : 30;

        String timezone = (request.getTimezone() != null && !request.getTimezone().isBlank())
                ? request.getTimezone()
                : userSettingsRepository.findByUserId(userId).map(UserSettings::getTimezone).orElse("UTC");

        ZoneId zoneId = resolveZoneId(timezone);
        LocalDate startDate = (request.getStartDate() != null) ? request.getStartDate() : LocalDate.now(zoneId);
        LocalDate targetEndDate = startDate.plusDays(duration - 1);

        // Deactivate existing ACTIVE roadmaps for this user
        List<Roadmap> activeRoadmaps = roadmapRepository.findActiveByUserId(userId);
        for (Roadmap active : activeRoadmaps) {
            active.setStatus("SUPERSEDED");
            roadmapRepository.save(active);
        }

        // Determine eligible questions
        List<Question> eligibleQuestions;
        if (request.getSelectedQuestionIds() != null && !request.getSelectedQuestionIds().isEmpty()) {
            eligibleQuestions = questionRepository.findAllById(request.getSelectedQuestionIds());
        } else {
            eligibleQuestions = questionRepository.findAllByOrderByIdAsc();
        }

        Roadmap roadmap = new Roadmap();
        roadmap.setUser(user);
        roadmap.setName(request.getName() != null && !request.getName().isBlank() ? request.getName() : "My DSA Mastery Roadmap");
        roadmap.setDurationDays(duration);
        roadmap.setStartDate(startDate);
        roadmap.setTargetEndDate(targetEndDate);
        roadmap.setTimezone(timezone);
        roadmap.setQuestionCountAtCreation(eligibleQuestions.size());
        roadmap.setScheduleVersion(1);
        roadmap.setStatus("ACTIVE");

        Roadmap savedRoadmap = roadmapRepository.save(roadmap);

        // Fetch user's existing completed questions so progress is attached immediately
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (a, b) -> a));

        List<RoadmapScheduler.ScheduledDay> schedule = scheduler.generateSchedule(eligibleQuestions, duration, startDate);

        for (RoadmapScheduler.ScheduledDay sd : schedule) {
            RoadmapDay day = new RoadmapDay();
            day.setRoadmap(savedRoadmap);
            day.setDayNumber(sd.dayNumber());
            day.setScheduledDate(sd.scheduledDate());
            day.setPlannedQuestionCount(sd.questions().size());
            day.setStatus(calculateInitialDayStatus(sd.scheduledDate(), LocalDate.now(zoneId)));

            RoadmapDay savedDay = roadmapDayRepository.save(day);

            int order = 1;
            for (Question q : sd.questions()) {
                RoadmapTask task = new RoadmapTask();
                task.setRoadmap(savedRoadmap);
                task.setRoadmapDay(savedDay);
                task.setQuestion(q);
                task.setDisplayOrder(order++);

                UserQuestionProgress prog = progressMap.get(q.getId());
                if (prog != null && prog.getStatus() == ProgressStatus.DONE) {
                    task.setAssignmentStatus("COMPLETED");
                    task.setCompletedAt(prog.getDateSolved() != null ? prog.getDateSolved().atStartOfDay(ZoneId.of("UTC")).toInstant() : Instant.now());
                } else {
                    task.setAssignmentStatus("PENDING");
                }
                roadmapTaskRepository.save(task);
            }
        }

        // Synchronize UserSettings challengeStartDate with the active roadmap start date
        userSettingsRepository.findByUserId(userId).ifPresent(settings -> {
            settings.setChallengeStartDate(startDate);
            userSettingsRepository.save(settings);
        });

        log.info("Created Hybrid Personalized Roadmap {} for user {} (duration: {} days, questions: {})",
                savedRoadmap.getId(), userId, duration, eligibleQuestions.size());

        return getActiveRoadmap(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public RoadmapOverviewResponse getActiveRoadmap(Long userId) {
        Roadmap roadmap = roadmapRepository.findFirstActiveByUserId(userId)
                .orElse(null);

        if (roadmap == null) {
            return null;
        }

        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        List<RoadmapTask> allTasks = roadmapTaskRepository.findAllWithQuestionByRoadmapId(roadmap.getId());
        List<RoadmapDay> allDays = roadmapDayRepository.findByRoadmapIdOrderByDayNumberAsc(roadmap.getId());
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (a, b) -> a));

        int totalQ = allTasks.size();
        int completedQ = 0;
        int plannedToDate = 0;
        int todayPlanned = 0;
        int todayCompleted = 0;

        int currentDayNumber = 1;
        long daysDiff = ChronoUnit.DAYS.between(roadmap.getStartDate(), today) + 1;
        if (daysDiff < 1) {
            currentDayNumber = 1;
        } else if (daysDiff > roadmap.getDurationDays()) {
            currentDayNumber = roadmap.getDurationDays();
        } else {
            currentDayNumber = (int) daysDiff;
        }

        for (RoadmapTask t : allTasks) {
            boolean isDone = "COMPLETED".equalsIgnoreCase(t.getAssignmentStatus()) ||
                    (progressMap.containsKey(t.getQuestion().getId()) &&
                            progressMap.get(t.getQuestion().getId()).getStatus() == ProgressStatus.DONE);
            if (isDone) {
                completedQ++;
            }
        }

        for (RoadmapDay d : allDays) {
            if (d.getDayNumber() <= currentDayNumber) {
                plannedToDate += d.getPlannedQuestionCount();
            }
            if (d.getScheduledDate().isEqual(today)) {
                todayPlanned = d.getPlannedQuestionCount();
                List<RoadmapTask> dayTasks = roadmapTaskRepository.findByRoadmapDayIdOrderByDisplayOrderAsc(d.getId());
                for (RoadmapTask dt : dayTasks) {
                    if ("COMPLETED".equalsIgnoreCase(dt.getAssignmentStatus()) ||
                            (progressMap.containsKey(dt.getQuestion().getId()) &&
                                    progressMap.get(dt.getQuestion().getId()).getStatus() == ProgressStatus.DONE)) {
                        todayCompleted++;
                    }
                }
            }
        }

        int remaining = Math.max(0, totalQ - completedQ);
        double progressPct = totalQ > 0 ? (completedQ * 100.0) / totalQ : 0.0;
        int paceVariance = completedQ - plannedToDate;

        String paceStatus;
        String paceMessage;
        if (paceVariance > 2) {
            paceStatus = "AHEAD";
            paceMessage = "You're " + paceVariance + " questions ahead of your planned schedule! Outstanding pace!";
        } else if (paceVariance < -2) {
            paceStatus = "BEHIND";
            paceMessage = "You're " + Math.abs(paceVariance) + " questions behind schedule. Review adaptive recommendations below.";
        } else {
            paceStatus = "ON_TRACK";
            paceMessage = "You're on track with your planned schedule! Keep it up!";
        }

        LocalDate projectedFinish = null;
        if (completedQ > 0 && currentDayNumber > 0) {
            double actualRate = (double) completedQ / currentDayNumber;
            if (actualRate > 0) {
                long remainingDaysEst = (long) Math.ceil(remaining / actualRate);
                projectedFinish = today.plusDays(remainingDaysEst);
            }
        }

        RoadmapOverviewResponse resp = new RoadmapOverviewResponse();
        resp.setId(roadmap.getId());
        resp.setName(roadmap.getName());
        resp.setDurationDays(roadmap.getDurationDays());
        resp.setStartDate(roadmap.getStartDate());
        resp.setTargetEndDate(roadmap.getTargetEndDate());
        resp.setStatus(roadmap.getStatus());
        resp.setTimezone(roadmap.getTimezone());
        resp.setTotalQuestions(totalQ);
        resp.setCompletedQuestions(completedQ);
        resp.setRemainingQuestions(remaining);
        resp.setProgressPercentage(Math.round(progressPct * 10.0) / 10.0);
        resp.setCurrentDayNumber(currentDayNumber);
        resp.setPlannedToDate(plannedToDate);
        resp.setPaceVariance(paceVariance);
        resp.setPaceStatus(paceStatus);
        resp.setPaceMessage(paceMessage);
        resp.setTodayPlannedCount(todayPlanned);
        resp.setTodayCompletedCount(todayCompleted);
        resp.setScheduleVersion(roadmap.getScheduleVersion());
        resp.setProjectedFinishDate(projectedFinish);

        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoadmapDayResponse> getRoadmapDays(Long userId, Long roadmapId) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        List<RoadmapDay> days = roadmapDayRepository.findAllWithTasksByRoadmapId(roadmapId);
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (a, b) -> a));

        List<RoadmapDayResponse> result = new ArrayList<>();
        for (RoadmapDay d : days) {
            RoadmapDayResponse dr = new RoadmapDayResponse();
            dr.setId(d.getId());
            dr.setDayNumber(d.getDayNumber());
            dr.setScheduledDate(d.getScheduledDate());
            dr.setPlannedQuestionCount(d.getPlannedQuestionCount());

            int dayDone = 0;
            List<RoadmapTaskResponse> taskResponses = new ArrayList<>();
            for (RoadmapTask t : d.getTasks()) {
                RoadmapTaskResponse tr = mapTaskResponse(t, progressMap);
                if (tr.isCompleted()) dayDone++;
                taskResponses.add(tr);
            }
            dr.setCompletedQuestionCount(dayDone);
            dr.setTasks(taskResponses);
            dr.setStatus(determineDayStatus(d.getScheduledDate(), today, dayDone, d.getPlannedQuestionCount()));

            result.add(dr);
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public RoadmapDayResponse getRoadmapDay(Long userId, Long roadmapId, int dayNumber) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        RoadmapDay day = roadmapDayRepository.findByRoadmapIdAndDayNumber(roadmapId, dayNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap day " + dayNumber + " not found for roadmap: " + roadmapId));

        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        List<RoadmapTask> tasks = roadmapTaskRepository.findAllWithQuestionByRoadmapDayId(day.getId());
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (a, b) -> a));

        RoadmapDayResponse dr = new RoadmapDayResponse();
        dr.setId(day.getId());
        dr.setDayNumber(day.getDayNumber());
        dr.setScheduledDate(day.getScheduledDate());
        dr.setPlannedQuestionCount(day.getPlannedQuestionCount());

        int dayDone = 0;
        List<RoadmapTaskResponse> taskResponses = new ArrayList<>();
        for (RoadmapTask t : tasks) {
            RoadmapTaskResponse tr = mapTaskResponse(t, progressMap);
            if (tr.isCompleted()) dayDone++;
            taskResponses.add(tr);
        }
        dr.setCompletedQuestionCount(dayDone);
        dr.setTasks(taskResponses);
        dr.setStatus(determineDayStatus(day.getScheduledDate(), today, dayDone, day.getPlannedQuestionCount()));

        return dr;
    }

    @Override
    @Transactional(readOnly = true)
    public RoadmapDayResponse getTodayRoadmap(Long userId) {
        Roadmap roadmap = roadmapRepository.findFirstActiveByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No active roadmap found for user"));

        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        RoadmapDay day = roadmapDayRepository.findByRoadmapIdAndScheduledDate(roadmap.getId(), today)
                .orElse(null);

        if (day == null) {
            // If before start date, return day 1
            if (today.isBefore(roadmap.getStartDate())) {
                return getRoadmapDay(userId, roadmap.getId(), 1);
            }
            // If after target end date, return last day
            return getRoadmapDay(userId, roadmap.getId(), roadmap.getDurationDays());
        }

        return getRoadmapDay(userId, roadmap.getId(), day.getDayNumber());
    }

    @Override
    @Transactional(readOnly = true)
    public RoadmapPreviewResponse previewSchedule(CreateRoadmapRequest request) {
        int duration = (request.getDurationDays() != null && request.getDurationDays() > 0)
                ? request.getDurationDays() : 30;
        LocalDate startDate = (request.getStartDate() != null) ? request.getStartDate() : LocalDate.now();
        LocalDate targetEndDate = startDate.plusDays(duration - 1);

        List<Question> eligible;
        if (request.getSelectedQuestionIds() != null && !request.getSelectedQuestionIds().isEmpty()) {
            eligible = questionRepository.findAllById(request.getSelectedQuestionIds());
        } else {
            eligible = questionRepository.findAllByOrderByIdAsc();
        }

        List<RoadmapScheduler.ScheduledDay> schedule = scheduler.generateSchedule(eligible, duration, startDate);

        int minDaily = Integer.MAX_VALUE;
        int maxDaily = 0;
        Map<String, Integer> topicDist = new LinkedHashMap<>();
        Map<String, Integer> diffDist = new LinkedHashMap<>();

        for (RoadmapScheduler.ScheduledDay sd : schedule) {
            int count = sd.questions().size();
            minDaily = Math.min(minDaily, count);
            maxDaily = Math.max(maxDaily, count);
            for (Question q : sd.questions()) {
                String t = q.getTopic() != null ? q.getTopic().getName() : "General";
                topicDist.put(t, topicDist.getOrDefault(t, 0) + 1);

                String d = q.getDifficulty() != null ? q.getDifficulty().name() : "Medium";
                diffDist.put(d, diffDist.getOrDefault(d, 0) + 1);
            }
        }

        RoadmapPreviewResponse resp = new RoadmapPreviewResponse();
        resp.setDurationDays(duration);
        resp.setStartDate(startDate);
        resp.setTargetEndDate(targetEndDate);
        resp.setTotalQuestions(eligible.size());
        resp.setDailyAverage(Math.round(((double) eligible.size() / duration) * 10.0) / 10.0);
        resp.setMinDailyQuestions(eligible.isEmpty() ? 0 : minDaily);
        resp.setMaxDailyQuestions(maxDaily);
        resp.setTopicDistribution(topicDist);
        resp.setDifficultyDistribution(diffDist);

        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public ReplanProposalResponse getReplanProposal(Long userId, Long roadmapId) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        List<RoadmapTask> allTasks = roadmapTaskRepository.findAllWithQuestionByRoadmapId(roadmapId);
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (a, b) -> a));

        int totalQ = allTasks.size();
        int completedQ = 0;
        for (RoadmapTask t : allTasks) {
            if ("COMPLETED".equalsIgnoreCase(t.getAssignmentStatus()) ||
                    (progressMap.containsKey(t.getQuestion().getId()) &&
                            progressMap.get(t.getQuestion().getId()).getStatus() == ProgressStatus.DONE)) {
                completedQ++;
            }
        }

        int remainingQ = Math.max(0, totalQ - completedQ);
        long daysRemaining = ChronoUnit.DAYS.between(today, roadmap.getTargetEndDate()) + 1;
        long elapsedDays = ChronoUnit.DAYS.between(roadmap.getStartDate(), today) + 1;

        double actualDailyRate = elapsedDays > 0 ? (double) completedQ / elapsedDays : 0.0;

        ReplanProposalResponse resp = new ReplanProposalResponse();
        resp.setRoadmapId(roadmap.getId());
        resp.setCurrentScheduleVersion(roadmap.getScheduleVersion());
        resp.setCompletedQuestions(completedQ);
        resp.setRemainingQuestions(remainingQ);
        resp.setRemainingDaysCurrentPlan((int) Math.max(0, daysRemaining));
        resp.setCurrentActualDailyPace(Math.round(actualDailyRate * 10.0) / 10.0);

        if (daysRemaining <= 0 && remainingQ > 0) {
            // Target date has passed with questions left
            resp.setStatusAssessment("CRITICAL_BEHIND");
            int extensionDays = (int) Math.ceil(remainingQ / 4.0); // assume 4 per day
            resp.setSuggestedExtensionDays(extensionDays);
            resp.setSuggestedNewTargetEndDate(today.plusDays(extensionDays));
            resp.setSuggestedNewDailyTarget(4);
            resp.setProposalMessage("Your target end date has passed with " + remainingQ +
                    " questions remaining. Extend roadmap by " + extensionDays +
                    " days with a comfortable target of 4 questions/day.");
        } else if (daysRemaining > 0 && remainingQ > 0) {
            int currentReqDaily = (int) Math.ceil((double) remainingQ / daysRemaining);
            if (currentReqDaily > 8) {
                resp.setStatusAssessment("BEHIND");
                int reasonableDaily = 5;
                int neededDays = (int) Math.ceil((double) remainingQ / reasonableDaily);
                int extension = (int) (neededDays - daysRemaining);
                resp.setSuggestedExtensionDays(Math.max(7, extension));
                resp.setSuggestedNewTargetEndDate(roadmap.getTargetEndDate().plusDays(Math.max(7, extension)));
                resp.setSuggestedNewDailyTarget(reasonableDaily);
                resp.setProposalMessage("Maintaining the current deadline requires " + currentReqDaily +
                        " questions/day. We recommend extending target end date by " + Math.max(7, extension) +
                        " days to maintain a steady 5 questions/day target.");
            } else {
                resp.setStatusAssessment(actualDailyRate >= currentReqDaily ? "AHEAD" : "ON_TRACK");
                resp.setSuggestedNewDailyTarget(currentReqDaily);
                resp.setSuggestedNewTargetEndDate(roadmap.getTargetEndDate());
                resp.setSuggestedExtensionDays(0);
                resp.setProposalMessage("You are well positioned! Your adjusted daily target to complete on time is " +
                        currentReqDaily + " questions/day.");
            }
        } else {
            resp.setStatusAssessment("ON_TRACK");
            resp.setSuggestedNewDailyTarget(0);
            resp.setSuggestedNewTargetEndDate(roadmap.getTargetEndDate());
            resp.setSuggestedExtensionDays(0);
            resp.setProposalMessage("All roadmap questions completed! Congratulations on mastering your curriculum!");
        }

        return resp;
    }

    @Override
    public RoadmapOverviewResponse acceptReplan(Long userId, Long roadmapId, AcceptReplanRequest request) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        if (request.getReason() == null || request.getReason().isBlank()) {
            throw new BadRequestException("Reason is required to accept a schedule replan");
        }

        LocalDate oldEndDate = roadmap.getTargetEndDate();
        LocalDate newEndDate = oldEndDate;

        if (request.getRevisedTargetEndDate() != null) {
            newEndDate = request.getRevisedTargetEndDate();
        } else if (request.getExtendDays() != null && request.getExtendDays() > 0) {
            newEndDate = oldEndDate.plusDays(request.getExtendDays());
        }

        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        // Fetch remaining PENDING tasks
        List<RoadmapTask> allTasks = roadmapTaskRepository.findAllWithQuestionByRoadmapId(roadmapId);
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (a, b) -> a));

        List<RoadmapTask> pendingTasks = new ArrayList<>();
        for (RoadmapTask t : allTasks) {
            boolean isDone = "COMPLETED".equalsIgnoreCase(t.getAssignmentStatus()) ||
                    (progressMap.containsKey(t.getQuestion().getId()) &&
                            progressMap.get(t.getQuestion().getId()).getStatus() == ProgressStatus.DONE);
            if (!isDone) {
                pendingTasks.add(t);
            }
        }

        long futureDaysCount = ChronoUnit.DAYS.between(today, newEndDate) + 1;
        if (futureDaysCount < 1) {
            futureDaysCount = 1;
            newEndDate = today;
        }

        // Reschedule pending tasks across future days
        int newDurationDays = (int) ChronoUnit.DAYS.between(roadmap.getStartDate(), newEndDate) + 1;
        roadmap.setDurationDays(newDurationDays);
        roadmap.setTargetEndDate(newEndDate);
        int oldVersion = roadmap.getScheduleVersion();
        roadmap.setScheduleVersion(oldVersion + 1);

        // Ensure RoadmapDay records exist up through newDurationDays
        List<RoadmapDay> existingDays = roadmapDayRepository.findByRoadmapIdOrderByDayNumberAsc(roadmapId);
        Map<Integer, RoadmapDay> dayMap = existingDays.stream().collect(Collectors.toMap(RoadmapDay::getDayNumber, d -> d));

        for (int d = 1; d <= newDurationDays; d++) {
            if (!dayMap.containsKey(d)) {
                RoadmapDay newDay = new RoadmapDay();
                newDay.setRoadmap(roadmap);
                newDay.setDayNumber(d);
                newDay.setScheduledDate(roadmap.getStartDate().plusDays(d - 1));
                newDay.setPlannedQuestionCount(0);
                newDay.setStatus(calculateInitialDayStatus(newDay.getScheduledDate(), today));
                RoadmapDay saved = roadmapDayRepository.save(newDay);
                dayMap.put(d, saved);
            }
        }

        // Reassign pending tasks starting from today or next upcoming day
        int startDayNumber = (int) ChronoUnit.DAYS.between(roadmap.getStartDate(), today) + 1;
        if (startDayNumber < 1) startDayNumber = 1;

        int availableDays = Math.max(1, newDurationDays - startDayNumber + 1);
        int basePerDay = pendingTasks.size() / availableDays;
        int rem = pendingTasks.size() % availableDays;

        int taskIdx = 0;
        for (int d = startDayNumber; d <= newDurationDays && taskIdx < pendingTasks.size(); d++) {
            RoadmapDay rDay = dayMap.get(d);
            int countForDay = basePerDay + ((d - startDayNumber) < rem ? 1 : 0);
            for (int i = 0; i < countForDay && taskIdx < pendingTasks.size(); i++) {
                RoadmapTask task = pendingTasks.get(taskIdx++);
                task.setRoadmapDay(rDay);
                roadmapTaskRepository.save(task);
            }
        }

        // Update planned count on future days
        for (int d = startDayNumber; d <= newDurationDays; d++) {
            RoadmapDay rDay = dayMap.get(d);
            List<RoadmapTask> dayTasks = roadmapTaskRepository.findByRoadmapDayIdOrderByDisplayOrderAsc(rDay.getId());
            rDay.setPlannedQuestionCount(dayTasks.size());
            roadmapDayRepository.save(rDay);
        }

        // Record revision log
        RoadmapRevision revision = new RoadmapRevision();
        revision.setRoadmap(roadmap);
        revision.setPreviousScheduleVersion(oldVersion);
        revision.setNewScheduleVersion(oldVersion + 1);
        revision.setReason(request.getReason());
        revision.setOldTargetEndDate(oldEndDate);
        revision.setNewTargetEndDate(newEndDate);
        revision.setOldDailyWorkload(null);
        revision.setNewDailyWorkload(request.getRevisedDailyTarget());
        roadmapRevisionRepository.save(revision);

        roadmapRepository.save(roadmap);
        log.info("Applied schedule replan for roadmap {}: extended from {} to {} (reason: {})",
                roadmapId, oldEndDate, newEndDate, request.getReason());

        return getActiveRoadmap(userId);
    }

    @Override
    public RoadmapOverviewResponse includeNewCatalogQuestions(Long userId, Long roadmapId) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        List<RoadmapTask> existingTasks = roadmapTaskRepository.findByRoadmapId(roadmapId);
        Set<Integer> existingQIds = existingTasks.stream().map(t -> t.getQuestion().getId()).collect(Collectors.toSet());

        List<Question> allQuestions = questionRepository.findAllByOrderByIdAsc();
        List<Question> newQuestions = allQuestions.stream()
                .filter(q -> !existingQIds.contains(q.getId()))
                .toList();

        if (newQuestions.isEmpty()) {
            return getActiveRoadmap(userId);
        }

        // Append to the final days of the roadmap
        List<RoadmapDay> allDays = roadmapDayRepository.findByRoadmapIdOrderByDayNumberAsc(roadmapId);
        RoadmapDay lastDay = allDays.get(allDays.size() - 1);

        int order = lastDay.getTasks().size() + 1;
        for (Question q : newQuestions) {
            RoadmapTask task = new RoadmapTask();
            task.setRoadmap(roadmap);
            task.setRoadmapDay(lastDay);
            task.setQuestion(q);
            task.setDisplayOrder(order++);
            task.setAssignmentStatus("PENDING");
            roadmapTaskRepository.save(task);
        }

        lastDay.setPlannedQuestionCount(lastDay.getPlannedQuestionCount() + newQuestions.size());
        roadmapDayRepository.save(lastDay);

        roadmap.setQuestionCountAtCreation(roadmap.getQuestionCountAtCreation() + newQuestions.size());
        roadmapRepository.save(roadmap);

        log.info("Explicitly included {} new catalog questions into roadmap {}", newQuestions.size(), roadmapId);
        return getActiveRoadmap(userId);
    }

    @Override
    public RoadmapOverviewResponse pauseRoadmap(Long userId, Long roadmapId) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        roadmap.setStatus("PAUSED");
        roadmapRepository.save(roadmap);
        return getActiveRoadmap(userId);
    }

    @Override
    public RoadmapOverviewResponse resumeRoadmap(Long userId, Long roadmapId) {
        Roadmap roadmap = getRoadmapOrThrow(roadmapId, userId);
        roadmap.setStatus("ACTIVE");
        roadmapRepository.save(roadmap);
        return getActiveRoadmap(userId);
    }

    private Roadmap getRoadmapOrThrow(Long roadmapId, Long userId) {
        return roadmapRepository.findByIdAndUserId(roadmapId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap not found or access denied for ID: " + roadmapId));
    }

    private RoadmapTaskResponse mapTaskResponse(RoadmapTask t, Map<Integer, UserQuestionProgress> progressMap) {
        Question q = t.getQuestion();
        boolean isDone = "COMPLETED".equalsIgnoreCase(t.getAssignmentStatus()) ||
                (progressMap.containsKey(q.getId()) && progressMap.get(q.getId()).getStatus() == ProgressStatus.DONE);

        RoadmapTaskResponse resp = new RoadmapTaskResponse();
        resp.setId(t.getId());
        resp.setQuestionId(q.getId());
        resp.setProblem(q.getProblem());
        resp.setDifficulty(q.getDifficulty() != null ? q.getDifficulty().name() : "Medium");
        resp.setTopic(q.getTopic() != null ? q.getTopic().getName() : "General");
        resp.setTopicId(q.getTopic() != null ? q.getTopic().getId() : null);
        resp.setSection(q.getSection());
        resp.setLink(q.getLink());
        resp.setKeyIdea(q.getKeyIdea());
        resp.setPattern(q.getPatternName());
        resp.setAssignmentStatus(isDone ? "COMPLETED" : t.getAssignmentStatus());
        resp.setDisplayOrder(t.getDisplayOrder());
        resp.setCompleted(isDone);
        return resp;
    }

    private String calculateInitialDayStatus(LocalDate scheduledDate, LocalDate today) {
        if (scheduledDate.isEqual(today)) return "active";
        if (scheduledDate.isAfter(today)) return "upcoming";
        return "missed";
    }

    private String determineDayStatus(LocalDate scheduledDate, LocalDate today, int completed, int planned) {
        if (completed >= planned && planned > 0) return "completed";
        if (scheduledDate.isEqual(today)) return "active";
        if (scheduledDate.isAfter(today)) {
            return scheduledDate.isEqual(today.plusDays(1)) ? "upcoming" : "locked";
        }
        return (completed > 0) ? "active" : "missed";
    }

    private ZoneId resolveZoneId(String tz) {
        try {
            return (tz != null && !tz.isBlank()) ? ZoneId.of(tz) : ZoneId.of("UTC");
        } catch (Exception e) {
            return ZoneId.of("UTC");
        }
    }
}
