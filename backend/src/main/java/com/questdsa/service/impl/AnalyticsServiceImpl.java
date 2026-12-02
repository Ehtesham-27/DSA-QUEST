package com.questdsa.service.impl;

import com.questdsa.dto.*;
import com.questdsa.entity.FocusSession;
import com.questdsa.entity.ProgressStatus;
import com.questdsa.entity.Question;
import com.questdsa.entity.Topic;
import com.questdsa.entity.UserSettings;
import com.questdsa.repository.*;
import com.questdsa.service.AnalyticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsServiceImpl.class);

    private final QuestionRepository questionRepository;
    private final TopicRepository topicRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final DailyActivityRepository dailyActivityRepository;
    private final FocusSessionRepository focusSessionRepository;
    private final UserSettingsRepository userSettingsRepository;

    public AnalyticsServiceImpl(QuestionRepository questionRepository,
                                TopicRepository topicRepository,
                                UserQuestionProgressRepository progressRepository,
                                XpTransactionRepository xpTransactionRepository,
                                DailyActivityRepository dailyActivityRepository,
                                FocusSessionRepository focusSessionRepository,
                                UserSettingsRepository userSettingsRepository) {
        this.questionRepository = questionRepository;
        this.topicRepository = topicRepository;
        this.progressRepository = progressRepository;
        this.xpTransactionRepository = xpTransactionRepository;
        this.dailyActivityRepository = dailyActivityRepository;
        this.focusSessionRepository = focusSessionRepository;
        this.userSettingsRepository = userSettingsRepository;
    }

    @Override
    public AnalyticsOverviewResponse getOverview(Long userId) {
        long totalQuestions = questionRepository.count();
        long completedQuestions = progressRepository.countByUserIdAndStatus(userId, ProgressStatus.DONE);
        long remainingQuestions = Math.max(0, totalQuestions - completedQuestions);
        double completionPercentage = totalQuestions > 0
                ? Math.round(((double) completedQuestions / totalQuestions) * 1000.0) / 10.0
                : 0.0;

        int totalXp = xpTransactionRepository.sumAmountByUserId(userId);

        LocalDate today = getUserToday(userId);
        List<LocalDate> activeDates = dailyActivityRepository.findActiveDatesByUserId(userId);
        int currentStreak = calculateCurrentStreak(activeDates, today);
        int longestStreak = calculateMaxStreak(activeDates);

        long totalFocusTime = focusSessionRepository.sumCompletedDurationByUserId(userId);

        return new AnalyticsOverviewResponse(
                totalQuestions,
                completedQuestions,
                remainingQuestions,
                completionPercentage,
                totalXp,
                currentStreak,
                longestStreak,
                totalFocusTime
        );
    }

    @Override
    public List<DailyAnalyticsResponse> getDailyAnalytics(Long userId, LocalDate startDate, LocalDate endDate) {
        ZoneId zoneId = getUserZoneId(userId);
        LocalDate today = LocalDate.now(zoneId);

        if (endDate == null) {
            endDate = today;
        }
        if (startDate == null) {
            startDate = endDate.minusDays(29);
        }
        if (startDate.isAfter(endDate)) {
            LocalDate tmp = startDate;
            startDate = endDate;
            endDate = tmp;
        }

        // Daily activity records in range
        Map<LocalDate, com.questdsa.entity.DailyActivity> activityMap = dailyActivityRepository
                .findByUserIdAndActivityDateBetweenOrderByActivityDateAsc(userId, startDate, endDate).stream()
                .collect(Collectors.toMap(com.questdsa.entity.DailyActivity::getActivityDate, d -> d));

        // Focus sessions in range
        Instant startInstant = startDate.atStartOfDay(zoneId).toInstant();
        Instant endInstant = endDate.plusDays(1).atStartOfDay(zoneId).toInstant();
        List<FocusSession> sessions = focusSessionRepository
                .findByUserIdAndCompletedTrueAndStartedAtBetweenOrderByStartedAtAsc(userId, startInstant, endInstant);

        Map<LocalDate, Long> focusDurationMap = new HashMap<>();
        for (FocusSession fs : sessions) {
            LocalDate date = fs.getStartedAt().atZone(zoneId).toLocalDate();
            focusDurationMap.put(date, focusDurationMap.getOrDefault(date, 0L) + fs.getDurationSeconds());
        }

        List<DailyAnalyticsResponse> result = new ArrayList<>();
        LocalDate curr = startDate;
        while (!curr.isAfter(endDate)) {
            com.questdsa.entity.DailyActivity da = activityMap.get(curr);
            int questions = da != null ? da.getQuestionsCompleted() : 0;
            int xp = da != null ? da.getXpEarned() : 0;
            long focus = focusDurationMap.getOrDefault(curr, 0L);

            result.add(new DailyAnalyticsResponse(curr, questions, xp, focus));
            curr = curr.plusDays(1);
        }

        return result;
    }

    @Override
    public List<WeeklyAnalyticsResponse> getWeeklyAnalytics(Long userId, Integer weeks) {
        int numWeeks = (weeks != null && weeks > 0) ? Math.min(weeks, 52) : 12;
        ZoneId zoneId = getUserZoneId(userId);
        LocalDate today = LocalDate.now(zoneId);

        // Align to current week ending today or Sunday
        LocalDate currentWeekEnd = today;
        LocalDate currentWeekStart = today.minusDays(6);

        LocalDate globalStart = currentWeekStart.minusWeeks(numWeeks - 1);
        List<DailyAnalyticsResponse> dailyList = getDailyAnalytics(userId, globalStart, currentWeekEnd);
        Map<LocalDate, DailyAnalyticsResponse> dailyMap = dailyList.stream()
                .collect(Collectors.toMap(DailyAnalyticsResponse::date, d -> d));

        List<WeeklyAnalyticsResponse> result = new ArrayList<>();
        for (int i = numWeeks - 1; i >= 0; i--) {
            LocalDate wStart = today.minusDays(6 + (long) i * 7);
            LocalDate wEnd = today.minusDays((long) i * 7);

            int qSum = 0;
            int xpSum = 0;
            long focusSum = 0;

            LocalDate c = wStart;
            while (!c.isAfter(wEnd)) {
                DailyAnalyticsResponse d = dailyMap.get(c);
                if (d != null) {
                    qSum += d.questionsCompleted();
                    xpSum += d.xpEarned();
                    focusSum += d.focusDurationSeconds();
                }
                c = c.plusDays(1);
            }

            result.add(new WeeklyAnalyticsResponse(wStart, wEnd, qSum, xpSum, focusSum));
        }

        return result;
    }

    @Override
    public List<MonthlyAnalyticsResponse> getMonthlyAnalytics(Long userId, Integer months) {
        int numMonths = (months != null && months > 0) ? Math.min(months, 24) : 6;
        ZoneId zoneId = getUserZoneId(userId);
        LocalDate today = LocalDate.now(zoneId);

        YearMonth currentYm = YearMonth.from(today);
        YearMonth startYm = currentYm.minusMonths(numMonths - 1);

        LocalDate startDate = startYm.atDay(1);
        LocalDate endDate = today;

        List<DailyAnalyticsResponse> dailyList = getDailyAnalytics(userId, startDate, endDate);
        Map<String, List<DailyAnalyticsResponse>> grouped = dailyList.stream()
                .collect(Collectors.groupingBy(d -> d.date().toString().substring(0, 7)));

        List<MonthlyAnalyticsResponse> result = new ArrayList<>();
        YearMonth ym = startYm;
        while (!ym.isAfter(currentYm)) {
            String ymStr = ym.toString();
            List<DailyAnalyticsResponse> days = grouped.getOrDefault(ymStr, Collections.emptyList());

            int qSum = days.stream().mapToInt(DailyAnalyticsResponse::questionsCompleted).sum();
            int xpSum = days.stream().mapToInt(DailyAnalyticsResponse::xpEarned).sum();
            long focusSum = days.stream().mapToLong(DailyAnalyticsResponse::focusDurationSeconds).sum();

            result.add(new MonthlyAnalyticsResponse(ymStr, qSum, xpSum, focusSum));
            ym = ym.plusMonths(1);
        }

        return result;
    }

    @Override
    public DifficultyAnalyticsResponse getDifficultyAnalytics(Long userId) {
        DifficultyProgressDto easy = buildDifficultyDto(userId, Question.Difficulty.Easy);
        DifficultyProgressDto medium = buildDifficultyDto(userId, Question.Difficulty.Medium);
        DifficultyProgressDto hard = buildDifficultyDto(userId, Question.Difficulty.Hard);

        return new DifficultyAnalyticsResponse(easy, medium, hard);
    }

    private DifficultyProgressDto buildDifficultyDto(Long userId, Question.Difficulty difficulty) {
        long total = questionRepository.findByDifficultyOrderByIdAsc(difficulty).size();
        long completed = progressRepository.countByUserIdAndStatusAndDifficulty(userId, ProgressStatus.DONE, difficulty);
        long remaining = Math.max(0, total - completed);
        double percentage = total > 0
                ? Math.round(((double) completed / total) * 1000.0) / 10.0
                : 0.0;

        return new DifficultyProgressDto(difficulty.name(), total, completed, remaining, percentage);
    }

    @Override
    public TopicAnalyticsResponse getTopicAnalytics(Long userId) {
        List<Topic> allTopics = topicRepository.findAllByOrderByStepOrderAsc();
        List<Object[]> completedCounts = progressRepository.countCompletedGroupByTopicId(userId, ProgressStatus.DONE);
        Map<Integer, Long> completedMap = new HashMap<>();
        for (Object[] row : completedCounts) {
            completedMap.put((Integer) row[0], (Long) row[1]);
        }

        List<TopicProgressDto> topicDtos = new ArrayList<>();
        TopicProgressDto strongest = null;
        TopicProgressDto weakest = null;

        for (Topic topic : allTopics) {
            long total = questionRepository.countByTopicId(topic.getId());
            long completed = completedMap.getOrDefault(topic.getId(), 0L);
            long remaining = Math.max(0, total - completed);
            double percentage = total > 0
                    ? Math.round(((double) completed / total) * 1000.0) / 10.0
                    : 0.0;

            TopicProgressDto dto = new TopicProgressDto(
                    topic.getId(),
                    topic.getName(),
                    total,
                    completed,
                    remaining,
                    percentage
            );
            topicDtos.add(dto);

            if (strongest == null || dto.completionPercentage() > strongest.completionPercentage()
                    || (dto.completionPercentage() == strongest.completionPercentage() && dto.completedQuestions() > strongest.completedQuestions())) {
                strongest = dto;
            }

            if (weakest == null || dto.completionPercentage() < weakest.completionPercentage()
                    || (dto.completionPercentage() == weakest.completionPercentage() && dto.remainingQuestions() > weakest.remainingQuestions())) {
                weakest = dto;
            }
        }

        return new TopicAnalyticsResponse(topicDtos, strongest, weakest);
    }

    @Override
    public FocusAnalyticsResponse getFocusAnalytics(Long userId) {
        long totalSessions = focusSessionRepository.countCompletedByUserId(userId);
        long totalDuration = focusSessionRepository.sumCompletedDurationByUserId(userId);
        double avgDuration = totalSessions > 0
                ? Math.round(((double) totalDuration / totalSessions) * 10.0) / 10.0
                : 0.0;

        ZoneId zoneId = getUserZoneId(userId);
        List<FocusSession> completedSessions = focusSessionRepository.findByUserIdAndCompletedTrueOrderByStartedAtAsc(userId);

        Map<LocalDate, List<FocusSession>> byDate = completedSessions.stream()
                .collect(Collectors.groupingBy(fs -> fs.getStartedAt().atZone(zoneId).toLocalDate(), TreeMap::new, Collectors.toList()));

        List<DailyFocusDto> trends = byDate.entrySet().stream()
                .map(e -> {
                    LocalDate date = e.getKey();
                    List<FocusSession> list = e.getValue();
                    int count = list.size();
                    long duration = list.stream().mapToLong(FocusSession::getDurationSeconds).sum();
                    return new DailyFocusDto(date, count, duration);
                })
                .toList();

        return new FocusAnalyticsResponse(totalSessions, totalDuration, avgDuration, trends);
    }

    private ZoneId getUserZoneId(Long userId) {
        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        if (settings == null || settings.getTimezone() == null || settings.getTimezone().trim().isEmpty()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(settings.getTimezone().trim());
        } catch (Exception e) {
            return ZoneId.systemDefault();
        }
    }

    private LocalDate getUserToday(Long userId) {
        return LocalDate.now(getUserZoneId(userId));
    }

    private int calculateCurrentStreak(List<LocalDate> activeDates, LocalDate today) {
        if (activeDates == null || activeDates.isEmpty()) {
            return 0;
        }

        LocalDate checkDate;
        if (activeDates.contains(today)) {
            checkDate = today;
        } else if (activeDates.contains(today.minusDays(1))) {
            checkDate = today.minusDays(1);
        } else {
            return 0;
        }

        int streak = 0;
        while (activeDates.contains(checkDate)) {
            streak++;
            checkDate = checkDate.minusDays(1);
        }
        return streak;
    }

    private int calculateMaxStreak(List<LocalDate> activeDates) {
        if (activeDates == null || activeDates.isEmpty()) {
            return 0;
        }

        int max = 1;
        int current = 1;

        for (int i = 0; i < activeDates.size() - 1; i++) {
            LocalDate currentDay = activeDates.get(i);
            LocalDate prevDay = activeDates.get(i + 1);

            if (ChronoUnit.DAYS.between(prevDay, currentDay) == 1) {
                current++;
                max = Math.max(max, current);
            } else {
                current = 1;
            }
        }
        return max;
    }
}
