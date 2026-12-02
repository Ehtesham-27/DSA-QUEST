package com.questdsa.service.impl;

import com.questdsa.dto.DailyActivityResponse;
import com.questdsa.dto.DailyActivitySummaryResponse;
import com.questdsa.entity.DailyActivity;
import com.questdsa.entity.User;
import com.questdsa.entity.UserSettings;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.DailyActivityRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.UserSettingsRepository;
import com.questdsa.service.DailyActivityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
public class DailyActivityServiceImpl implements DailyActivityService {

    private static final Logger log = LoggerFactory.getLogger(DailyActivityServiceImpl.class);

    private final DailyActivityRepository dailyActivityRepository;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;

    public DailyActivityServiceImpl(DailyActivityRepository dailyActivityRepository,
                                    UserRepository userRepository,
                                    UserSettingsRepository userSettingsRepository) {
        this.dailyActivityRepository = dailyActivityRepository;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DailyActivityResponse> getUserActivity(Long userId) {
        return dailyActivityRepository.findByUserIdOrderByActivityDateDesc(userId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DailyActivityResponse getTodayActivity(Long userId) {
        LocalDate today = getUserToday(userId);
        return dailyActivityRepository.findByUserIdAndActivityDate(userId, today)
                .map(this::mapToResponse)
                .orElseGet(() -> new DailyActivityResponse(null, today, 0, 0, true));
    }

    @Override
    @Transactional(readOnly = true)
    public DailyActivitySummaryResponse getActivitySummary(Long userId) {
        long totalActiveDays = dailyActivityRepository.countActiveDaysByUserId(userId);
        long totalQuestionsCompleted = dailyActivityRepository.sumQuestionsCompletedByUserId(userId);
        long totalXpEarned = dailyActivityRepository.sumXpEarnedByUserId(userId);

        LocalDate today = getUserToday(userId);
        int todayQuestions = dailyActivityRepository.findByUserIdAndActivityDate(userId, today)
                .map(DailyActivity::getQuestionsCompleted)
                .orElse(0);

        List<LocalDate> activeDates = dailyActivityRepository.findActiveDatesByUserId(userId);
        int currentStreak = calculateCurrentStreak(activeDates, today);
        int maxStreak = calculateMaxStreak(activeDates);

        return new DailyActivitySummaryResponse(
                totalActiveDays,
                currentStreak,
                maxStreak,
                totalQuestionsCompleted,
                totalXpEarned,
                todayQuestions
        );
    }

    @Override
    public void recordQuestionCompleted(Long userId, LocalDate dateSolved) {
        if (dateSolved == null) {
            dateSolved = getUserToday(userId);
        }

        LocalDate targetDate = dateSolved;
        DailyActivity activity = dailyActivityRepository.findByUserIdAndActivityDate(userId, targetDate)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
                    return new DailyActivity(user, targetDate);
                });

        activity.setQuestionsCompleted(activity.getQuestionsCompleted() + 1);
        activity.setStreakMaintained(true);
        dailyActivityRepository.save(activity);

        log.debug("Incremented questions completed for user {} on {}: total={}",
                userId, targetDate, activity.getQuestionsCompleted());
    }

    @Override
    public void recordQuestionUncompleted(Long userId, LocalDate dateSolved) {
        if (dateSolved == null) {
            dateSolved = getUserToday(userId);
        }

        LocalDate targetDate = dateSolved;
        dailyActivityRepository.findByUserIdAndActivityDate(userId, targetDate).ifPresent(activity -> {
            activity.setQuestionsCompleted(Math.max(0, activity.getQuestionsCompleted() - 1));
            dailyActivityRepository.save(activity);
            log.debug("Decremented questions completed for user {} on {}: total={}",
                    userId, targetDate, activity.getQuestionsCompleted());
        });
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

    private LocalDate getUserToday(Long userId) {
        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        String tz = settings != null ? settings.getTimezone() : "UTC";
        ZoneId zoneId;
        try {
            zoneId = ZoneId.of(tz != null ? tz.trim() : "UTC");
        } catch (Exception e) {
            zoneId = ZoneOffset.UTC;
        }
        return LocalDate.now(zoneId);
    }

    private DailyActivityResponse mapToResponse(DailyActivity d) {
        return new DailyActivityResponse(
                d.getId(),
                d.getActivityDate(),
                d.getQuestionsCompleted(),
                d.getXpEarned(),
                d.isStreakMaintained()
        );
    }
}
