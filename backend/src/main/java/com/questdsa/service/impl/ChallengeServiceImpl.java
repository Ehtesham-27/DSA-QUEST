package com.questdsa.service.impl;

import com.questdsa.dto.*;
import com.questdsa.entity.*;
import com.questdsa.exception.BadRequestException;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.*;
import com.questdsa.service.ChallengeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ChallengeServiceImpl implements ChallengeService {

    private static final Logger log = LoggerFactory.getLogger(ChallengeServiceImpl.class);

    private final ChallengeDayRepository challengeDayRepository;
    private final ChallengeDayQuestionRepository challengeDayQuestionRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final UserRepository userRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapDayRepository roadmapDayRepository;
    private final RoadmapTaskRepository roadmapTaskRepository;

    public ChallengeServiceImpl(ChallengeDayRepository challengeDayRepository,
                                ChallengeDayQuestionRepository challengeDayQuestionRepository,
                                UserQuestionProgressRepository progressRepository,
                                UserSettingsRepository userSettingsRepository,
                                UserRepository userRepository,
                                RoadmapRepository roadmapRepository,
                                RoadmapDayRepository roadmapDayRepository,
                                RoadmapTaskRepository roadmapTaskRepository) {
        this.challengeDayRepository = challengeDayRepository;
        this.challengeDayQuestionRepository = challengeDayQuestionRepository;
        this.progressRepository = progressRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.userRepository = userRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapDayRepository = roadmapDayRepository;
        this.roadmapTaskRepository = roadmapTaskRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ChallengeOverviewResponse getChallengeOverview(Long userId) {
        Roadmap activeRoadmap = roadmapRepository.findFirstActiveByUserId(userId).orElse(null);
        if (activeRoadmap != null) {
            return getRoadmapOverviewAsChallenge(userId, activeRoadmap);
        }

        UserSettings settings = getOrCreateSettings(userId);
        LocalDate startDate = settings.getChallengeStartDate();
        ZoneId zoneId = resolveZoneId(settings.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        Integer currentDay = calculateCurrentDay(startDate, today);

        List<ChallengeDay> days = challengeDayRepository.findAllByOrderByDayNumberAsc();
        List<ChallengeDayQuestion> allDayQuestions = challengeDayQuestionRepository.findAllWithQuestion();
        Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

        Map<Integer, List<ChallengeDayQuestion>> questionsByDay = allDayQuestions.stream()
                .collect(Collectors.groupingBy(cdq -> cdq.getChallengeDay().getDayNumber()));

        int completedDays = 0;
        int completedQuestions = 0;
        int totalQuestions = allDayQuestions.size();

        for (ChallengeDay day : days) {
            List<ChallengeDayQuestion> dayQuestions = questionsByDay.getOrDefault(day.getDayNumber(), Collections.emptyList());
            long dayDoneCount = dayQuestions.stream()
                    .filter(cdq -> {
                        UserQuestionProgress p = progressMap.get(cdq.getQuestion().getId());
                        return p != null && p.getStatus() == ProgressStatus.DONE;
                    })
                    .count();

            if (!dayQuestions.isEmpty() && dayDoneCount == dayQuestions.size()) {
                completedDays++;
            }
            completedQuestions += (int) dayDoneCount;
        }

        int remainingQuestions = Math.max(0, totalQuestions - completedQuestions);
        double percentage = totalQuestions > 0
                ? Math.round(((double) completedQuestions / totalQuestions) * 1000.0) / 10.0
                : 0.0;

        String status;
        if (startDate == null) {
            status = "NOT_STARTED";
        } else if (completedDays == 30) {
            status = "COMPLETED";
        } else if (currentDay != null && currentDay > 30) {
            status = "EXPIRED";
        } else if (currentDay != null && currentDay < 1) {
            status = "UPCOMING";
        } else {
            status = "ACTIVE";
        }

        return new ChallengeOverviewResponse(
                startDate,
                currentDay,
                status,
                days.size(),
                completedDays,
                totalQuestions,
                completedQuestions,
                remainingQuestions,
                percentage,
                settings.getDailyGoal()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChallengeDayResponse> getAllChallengeDays(Long userId) {
        Roadmap activeRoadmap = roadmapRepository.findFirstActiveByUserId(userId).orElse(null);
        if (activeRoadmap != null) {
            return getRoadmapDaysAsChallenge(userId, activeRoadmap);
        }

        UserSettings settings = getOrCreateSettings(userId);
        LocalDate startDate = settings.getChallengeStartDate();
        ZoneId zoneId = resolveZoneId(settings.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        Integer currentDay = calculateCurrentDay(startDate, today);

        List<ChallengeDay> days = challengeDayRepository.findAllByOrderByDayNumberAsc();
        List<ChallengeDayQuestion> allDayQuestions = challengeDayQuestionRepository.findAllWithQuestion();
        Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

        Map<Integer, List<ChallengeDayQuestion>> questionsByDay = allDayQuestions.stream()
                .collect(Collectors.groupingBy(cdq -> cdq.getChallengeDay().getDayNumber()));

        List<ChallengeDayResponse> result = new ArrayList<>();
        for (ChallengeDay day : days) {
            List<ChallengeDayQuestion> dayQuestions = questionsByDay.getOrDefault(day.getDayNumber(), Collections.emptyList());
            result.add(buildDayResponse(day, dayQuestions, progressMap, startDate, currentDay));
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public ChallengeDayResponse getChallengeDay(Long userId, Integer dayNumber) {
        Roadmap activeRoadmap = roadmapRepository.findFirstActiveByUserId(userId).orElse(null);
        if (activeRoadmap != null) {
            int durationDays = activeRoadmap.getDurationDays();
            if (dayNumber == null || dayNumber < 1 || dayNumber > durationDays) {
                throw new ResourceNotFoundException("Challenge day must be between 1 and " + durationDays + ", requested: " + dayNumber);
            }

            RoadmapDay day = roadmapDayRepository.findByRoadmapIdAndDayNumber(activeRoadmap.getId(), dayNumber)
                    .orElseThrow(() -> new ResourceNotFoundException("Challenge day not found with day number: " + dayNumber));

            List<RoadmapTask> tasks = roadmapTaskRepository.findAllWithQuestionByRoadmapDayId(day.getId());
            Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);
            ZoneId zoneId = resolveZoneId(activeRoadmap.getTimezone());
            LocalDate today = LocalDate.now(zoneId);
            Integer currentDay = calculateCurrentDay(activeRoadmap.getStartDate(), today);

            return buildRoadmapDayResponse(day, tasks, progressMap, activeRoadmap.getStartDate(), currentDay, durationDays);
        }

        if (dayNumber == null || dayNumber < 1 || dayNumber > 30) {
            throw new ResourceNotFoundException("Challenge day must be between 1 and 30, requested: " + dayNumber);
        }

        ChallengeDay day = challengeDayRepository.findByDayNumber(dayNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge day not found with day number: " + dayNumber));

        UserSettings settings = getOrCreateSettings(userId);
        LocalDate startDate = settings.getChallengeStartDate();
        ZoneId zoneId = resolveZoneId(settings.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        Integer currentDay = calculateCurrentDay(startDate, today);

        List<ChallengeDayQuestion> dayQuestions = challengeDayQuestionRepository.findByDayNumberWithQuestion(dayNumber);
        Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

        return buildDayResponse(day, dayQuestions, progressMap, startDate, currentDay);
    }

    @Override
    @Transactional(readOnly = true)
    public TodayChallengeResponse getTodayChallenge(Long userId) {
        Roadmap activeRoadmap = roadmapRepository.findFirstActiveByUserId(userId).orElse(null);
        if (activeRoadmap != null) {
            int durationDays = activeRoadmap.getDurationDays();
            LocalDate startDate = activeRoadmap.getStartDate();
            ZoneId zoneId = resolveZoneId(activeRoadmap.getTimezone());
            LocalDate today = LocalDate.now(zoneId);

            if (startDate == null) {
                return new TodayChallengeResponse(
                        false,
                        null,
                        null,
                        "Personalized roadmap has not been started yet. Please set a start date in settings."
                );
            }

            Integer currentDay = calculateCurrentDay(startDate, today);

            if (currentDay == null || currentDay < 1) {
                long daysUntil = ChronoUnit.DAYS.between(today, startDate);
                return new TodayChallengeResponse(
                        false,
                        currentDay,
                        null,
                        "Personalized roadmap is scheduled to start in " + daysUntil + " day(s) on " + startDate
                );
            }

            if (currentDay > durationDays) {
                ChallengeDayResponse lastDay = getChallengeDay(userId, durationDays);
                return new TodayChallengeResponse(
                        true,
                        currentDay,
                        lastDay,
                        durationDays + "-Day Personalized Roadmap period has concluded."
                );
            }

            ChallengeDayResponse todayDay = getChallengeDay(userId, currentDay);
            return new TodayChallengeResponse(
                    true,
                    currentDay,
                    todayDay,
                    "Day " + currentDay + " of your " + durationDays + "-Day Personalized Roadmap"
            );
        }

        UserSettings settings = getOrCreateSettings(userId);
        LocalDate startDate = settings.getChallengeStartDate();
        ZoneId zoneId = resolveZoneId(settings.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        if (startDate == null) {
            return new TodayChallengeResponse(
                    false,
                    null,
                    null,
                    "Challenge has not been started yet. Please set a challenge start date in settings."
            );
        }

        Integer currentDay = calculateCurrentDay(startDate, today);

        if (currentDay == null || currentDay < 1) {
            long daysUntil = ChronoUnit.DAYS.between(today, startDate);
            return new TodayChallengeResponse(
                    false,
                    currentDay,
                    null,
                    "Challenge is scheduled to start in " + daysUntil + " day(s) on " + startDate
            );
        }

        if (currentDay > 30) {
            ChallengeDayResponse lastDay = getChallengeDay(userId, 30);
            return new TodayChallengeResponse(
                    true,
                    currentDay,
                    lastDay,
                    "30-Day Master Challenge period has concluded."
            );
        }

        ChallengeDayResponse todayDay = getChallengeDay(userId, currentDay);
        return new TodayChallengeResponse(
                true,
                currentDay,
                todayDay,
                "Day " + currentDay + " of your 30-Day Master Challenge"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ChallengeProgressResponse getChallengeProgress(Long userId) {
        Roadmap activeRoadmap = roadmapRepository.findFirstActiveByUserId(userId).orElse(null);
        if (activeRoadmap != null) {
            int durationDays = activeRoadmap.getDurationDays();
            LocalDate startDate = activeRoadmap.getStartDate();
            ZoneId zoneId = resolveZoneId(activeRoadmap.getTimezone());
            LocalDate today = LocalDate.now(zoneId);

            Integer currentDay = calculateCurrentDay(startDate, today);

            List<RoadmapDay> days = roadmapDayRepository.findAllWithTasksByRoadmapId(activeRoadmap.getId());
            Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

            int completedDays = 0;
            int completedQuestions = 0;
            int totalQuestions = 0;

            for (RoadmapDay day : days) {
                List<RoadmapTask> dayTasks = day.getTasks();
                totalQuestions += dayTasks.size();
                long dayDoneCount = dayTasks.stream()
                        .filter(t -> {
                            UserQuestionProgress p = progressMap.get(t.getQuestion().getId());
                            return (p != null && p.getStatus() == ProgressStatus.DONE)
                                    || "COMPLETED".equalsIgnoreCase(t.getAssignmentStatus());
                        })
                        .count();

                if (!dayTasks.isEmpty() && dayDoneCount == dayTasks.size()) {
                    completedDays++;
                }
                completedQuestions += (int) dayDoneCount;
            }

            int remainingQuestions = Math.max(0, totalQuestions - completedQuestions);
            double percentage = totalQuestions > 0
                    ? Math.round(((double) completedQuestions / totalQuestions) * 1000.0) / 10.0
                    : 0.0;

            int daysRemaining = durationDays;
            if (currentDay != null) {
                if (currentDay >= 1 && currentDay <= durationDays) {
                    daysRemaining = Math.max(0, durationDays - currentDay);
                } else if (currentDay > durationDays) {
                    daysRemaining = 0;
                }
            }

            return new ChallengeProgressResponse(
                    days.size(),
                    completedDays,
                    currentDay,
                    totalQuestions,
                    completedQuestions,
                    remainingQuestions,
                    percentage,
                    startDate,
                    daysRemaining
            );
        }

        UserSettings settings = getOrCreateSettings(userId);
        LocalDate startDate = settings.getChallengeStartDate();
        ZoneId zoneId = resolveZoneId(settings.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        Integer currentDay = calculateCurrentDay(startDate, today);

        List<ChallengeDay> days = challengeDayRepository.findAllByOrderByDayNumberAsc();
        List<ChallengeDayQuestion> allDayQuestions = challengeDayQuestionRepository.findAllWithQuestion();
        Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

        Map<Integer, List<ChallengeDayQuestion>> questionsByDay = allDayQuestions.stream()
                .collect(Collectors.groupingBy(cdq -> cdq.getChallengeDay().getDayNumber()));

        int completedDays = 0;
        int completedQuestions = 0;
        int totalQuestions = allDayQuestions.size();

        for (ChallengeDay day : days) {
            List<ChallengeDayQuestion> dayQuestions = questionsByDay.getOrDefault(day.getDayNumber(), Collections.emptyList());
            long dayDoneCount = dayQuestions.stream()
                    .filter(cdq -> {
                        UserQuestionProgress p = progressMap.get(cdq.getQuestion().getId());
                        return p != null && p.getStatus() == ProgressStatus.DONE;
                    })
                    .count();

            if (!dayQuestions.isEmpty() && dayDoneCount == dayQuestions.size()) {
                completedDays++;
            }
            completedQuestions += (int) dayDoneCount;
        }

        int remainingQuestions = Math.max(0, totalQuestions - completedQuestions);
        double percentage = totalQuestions > 0
                ? Math.round(((double) completedQuestions / totalQuestions) * 1000.0) / 10.0
                : 0.0;

        int daysRemaining = 30;
        if (currentDay != null) {
            if (currentDay >= 1 && currentDay <= 30) {
                daysRemaining = Math.max(0, 30 - currentDay);
            } else if (currentDay > 30) {
                daysRemaining = 0;
            }
        }

        return new ChallengeProgressResponse(
                days.size(),
                completedDays,
                currentDay,
                totalQuestions,
                completedQuestions,
                remainingQuestions,
                percentage,
                startDate,
                daysRemaining
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ChallengeSettingsResponse getChallengeSettings(Long userId) {
        UserSettings settings = getOrCreateSettings(userId);
        return new ChallengeSettingsResponse(
                settings.getChallengeStartDate(),
                settings.getDailyGoal(),
                settings.getTimezone()
        );
    }

    private static final Set<Integer> SUPPORTED_DAILY_GOALS = Set.of(4, 6, 8);

    @Override
    public ChallengeSettingsResponse updateChallengeSettings(Long userId, UpdateChallengeSettingsRequest request) {
        UserSettings settings = getOrCreateSettings(userId);

        if (request.getDailyGoal() != null) {
            if (!SUPPORTED_DAILY_GOALS.contains(request.getDailyGoal())) {
                throw new BadRequestException("Invalid daily goal: " + request.getDailyGoal()
                        + ". Supported values are 4, 6, or 8 questions per day.");
            }
            settings.setDailyGoal(request.getDailyGoal());
        }

        // Allow updating or resetting start date without resetting question progress
        if (request.getChallengeStartDate() != null) {
            settings.setChallengeStartDate(request.getChallengeStartDate());
        }

        UserSettings saved = userSettingsRepository.save(settings);
        log.info("Updated challenge settings for user {}: startDate={}, goal={}",
                userId, saved.getChallengeStartDate(), saved.getDailyGoal());

        return new ChallengeSettingsResponse(
                saved.getChallengeStartDate(),
                saved.getDailyGoal(),
                saved.getTimezone()
        );
    }

    private ChallengeDayResponse buildDayResponse(ChallengeDay day,
                                                  List<ChallengeDayQuestion> dayQuestions,
                                                  Map<Integer, UserQuestionProgress> progressMap,
                                                  LocalDate startDate,
                                                  Integer currentDay) {
        List<ChallengeQuestionDetailResponse> questionDetails = new ArrayList<>();
        int completedCount = 0;

        for (ChallengeDayQuestion cdq : dayQuestions) {
            Question q = cdq.getQuestion();
            UserQuestionProgress p = progressMap.get(q.getId());

            ProgressStatus status = p != null ? p.getStatus() : ProgressStatus.NOT_STARTED;
            String notes = p != null ? p.getNotes() : "";
            LocalDate dateSolved = p != null ? p.getDateSolved() : null;
            boolean revision = p != null && p.isMarkedForRevision();
            boolean reattempt = p != null && p.isMarkedForReattempt();

            if (status == ProgressStatus.DONE) {
                completedCount++;
            }

            questionDetails.add(new ChallengeQuestionDetailResponse(
                    q.getId(),
                    q.getProblem(),
                    q.getTopic() != null ? q.getTopic().getName() : null,
                    q.getSection(),
                    q.getDifficulty(),
                    q.getLink(),
                    q.getKeyIdea(),
                    cdq.getDisplayOrder(),
                    status,
                    notes,
                    dateSolved,
                    revision,
                    reattempt
            ));
        }

        boolean isCompleted = !dayQuestions.isEmpty() && completedCount == dayQuestions.size();
        String dayStatus = calculateDayStatus(day.getDayNumber(), currentDay, isCompleted, completedCount, startDate);

        return new ChallengeDayResponse(
                day.getDayNumber(),
                day.getTitle(),
                day.getDescription(),
                day.getTargetQuestionsCount(),
                dayStatus,
                completedCount,
                dayQuestions.size(),
                isCompleted,
                questionDetails
        );
    }

    private String calculateDayStatus(int dayNumber, Integer currentDay, boolean isCompleted, int completedCount, LocalDate startDate) {
        return calculateDayStatusWithDuration(dayNumber, currentDay, isCompleted, completedCount, startDate, 30);
    }

    private String calculateDayStatusWithDuration(int dayNumber, Integer currentDay, boolean isCompleted, int completedCount, LocalDate startDate, int totalDays) {
        if (isCompleted) {
            return "completed";
        }
        if (startDate == null) {
            return "locked";
        }
        if (currentDay == null || currentDay < 1) {
            return dayNumber == 1 ? "upcoming" : "locked";
        }
        if (currentDay <= totalDays) {
            if (dayNumber == currentDay) {
                return "active";
            }
            if (dayNumber < currentDay) {
                return completedCount > 0 ? "active" : "missed";
            }
            if (dayNumber == currentDay + 1) {
                return "upcoming";
            }
            return "locked";
        }
        // Past last day
        return completedCount > 0 ? "active" : "missed";
    }

    // ---- Roadmap-backed helpers ----

    private ChallengeOverviewResponse getRoadmapOverviewAsChallenge(Long userId, Roadmap roadmap) {
        int durationDays = roadmap.getDurationDays();
        LocalDate startDate = roadmap.getStartDate();
        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        Integer currentDay = calculateCurrentDay(startDate, today);

        List<RoadmapDay> days = roadmapDayRepository.findAllWithTasksByRoadmapId(roadmap.getId());
        Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

        int completedDays = 0;
        int completedQuestions = 0;
        int totalQuestions = 0;

        for (RoadmapDay day : days) {
            List<RoadmapTask> dayTasks = day.getTasks();
            totalQuestions += dayTasks.size();
            long dayDone = dayTasks.stream()
                    .filter(t -> {
                        UserQuestionProgress p = progressMap.get(t.getQuestion().getId());
                        return (p != null && p.getStatus() == ProgressStatus.DONE)
                                || "COMPLETED".equalsIgnoreCase(t.getAssignmentStatus());
                    })
                    .count();
            if (!dayTasks.isEmpty() && dayDone == dayTasks.size()) completedDays++;
            completedQuestions += (int) dayDone;
        }

        int remainingQuestions = Math.max(0, totalQuestions - completedQuestions);
        double percentage = totalQuestions > 0
                ? Math.round(((double) completedQuestions / totalQuestions) * 1000.0) / 10.0
                : 0.0;

        String status;
        if (completedDays == durationDays && durationDays > 0) {
            status = "COMPLETED";
        } else if (currentDay != null && currentDay > durationDays) {
            status = "EXPIRED";
        } else if (currentDay != null && currentDay < 1) {
            status = "UPCOMING";
        } else {
            status = "ACTIVE";
        }

        UserSettings settings = getOrCreateSettings(userId);
        return new ChallengeOverviewResponse(
                startDate,
                currentDay,
                status,
                durationDays,
                completedDays,
                totalQuestions,
                completedQuestions,
                remainingQuestions,
                percentage,
                settings.getDailyGoal()
        );
    }

    private List<ChallengeDayResponse> getRoadmapDaysAsChallenge(Long userId, Roadmap roadmap) {
        int durationDays = roadmap.getDurationDays();
        LocalDate startDate = roadmap.getStartDate();
        ZoneId zoneId = resolveZoneId(roadmap.getTimezone());
        LocalDate today = LocalDate.now(zoneId);

        Integer currentDay = calculateCurrentDay(startDate, today);
        List<RoadmapDay> days = roadmapDayRepository.findAllWithTasksByRoadmapId(roadmap.getId());
        Map<Integer, UserQuestionProgress> progressMap = getUserProgressMap(userId);

        List<ChallengeDayResponse> result = new ArrayList<>();
        for (RoadmapDay day : days) {
            result.add(buildRoadmapDayResponse(day, day.getTasks(), progressMap, startDate, currentDay, durationDays));
        }
        return result;
    }

    private ChallengeDayResponse buildRoadmapDayResponse(RoadmapDay day,
                                                          List<RoadmapTask> tasks,
                                                          Map<Integer, UserQuestionProgress> progressMap,
                                                          LocalDate startDate,
                                                          Integer currentDay,
                                                          int totalDays) {
        List<ChallengeQuestionDetailResponse> questionDetails = new ArrayList<>();
        int completedCount = 0;

        int order = 1;
        for (RoadmapTask t : tasks) {
            Question q = t.getQuestion();
            UserQuestionProgress p = progressMap.get(q.getId());

            ProgressStatus status = (p != null) ? p.getStatus() :
                    ("COMPLETED".equalsIgnoreCase(t.getAssignmentStatus()) ? ProgressStatus.DONE : ProgressStatus.NOT_STARTED);
            String notes = p != null ? p.getNotes() : "";
            LocalDate dateSolved = p != null ? p.getDateSolved() : null;
            boolean revision = p != null && p.isMarkedForRevision();
            boolean reattempt = p != null && p.isMarkedForReattempt();

            if (status == ProgressStatus.DONE) completedCount++;

            questionDetails.add(new ChallengeQuestionDetailResponse(
                    q.getId(),
                    q.getProblem(),
                    q.getTopic() != null ? q.getTopic().getName() : null,
                    q.getSection(),
                    q.getDifficulty(),
                    q.getLink(),
                    q.getKeyIdea(),
                    t.getDisplayOrder() > 0 ? t.getDisplayOrder() : order,
                    status,
                    notes,
                    dateSolved,
                    revision,
                    reattempt
            ));
            order++;
        }

        boolean isCompleted = !tasks.isEmpty() && completedCount == tasks.size();
        String dayStatus = calculateDayStatusWithDuration(day.getDayNumber(), currentDay, isCompleted, completedCount, startDate, totalDays);

        return new ChallengeDayResponse(
                day.getDayNumber(),
                "Day " + day.getDayNumber(),
                "Personalized roadmap tasks for Day " + day.getDayNumber(),
                day.getPlannedQuestionCount(),
                dayStatus,
                completedCount,
                tasks.size(),
                isCompleted,
                questionDetails
        );
    }

    private Integer calculateCurrentDay(LocalDate startDate, LocalDate today) {
        if (startDate == null) {
            return null;
        }
        long daysDiff = ChronoUnit.DAYS.between(startDate, today);
        return (int) daysDiff + 1;
    }

    private ZoneId resolveZoneId(String tz) {
        if (tz == null || tz.trim().isEmpty()) {
            return ZoneOffset.UTC;
        }
        try {
            return ZoneId.of(tz.trim());
        } catch (Exception e) {
            return ZoneOffset.UTC;
        }
    }

    private Map<Integer, UserQuestionProgress> getUserProgressMap(Long userId) {
        return progressRepository.findByUserIdOrderByQuestionIdAsc(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p, (p1, p2) -> p1));
    }

    private UserSettings getOrCreateSettings(Long userId) {
        return userSettingsRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
                    UserSettings newSettings = new UserSettings(user);
                    return userSettingsRepository.save(newSettings);
                });
    }
}
