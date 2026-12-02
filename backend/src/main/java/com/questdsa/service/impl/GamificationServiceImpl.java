package com.questdsa.service.impl;

import com.questdsa.dto.*;
import com.questdsa.entity.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.*;
import com.questdsa.service.GamificationService;
import com.questdsa.service.UserActivityLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class GamificationServiceImpl implements GamificationService {

    private static final Logger log = LoggerFactory.getLogger(GamificationServiceImpl.class);

    private record LevelInfo(int level, String name, int minXp) {}

    private static final List<LevelInfo> LEVELS = List.of(
            new LevelInfo(1, "Beginner", 0),
            new LevelInfo(2, "Explorer", 200),
            new LevelInfo(3, "Problem Solver", 600),
            new LevelInfo(4, "Algorithm Hunter", 1200),
            new LevelInfo(5, "DSA Warrior", 2200),
            new LevelInfo(6, "DSA Master", 3600)
    );

    private final XpTransactionRepository xpTransactionRepository;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final QuestionRepository questionRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final ChallengeDayQuestionRepository challengeDayQuestionRepository;
    private final DailyActivityRepository dailyActivityRepository;
    private final RevisionRecordRepository revisionRecordRepository;
    private final UserActivityLogService userActivityLogService;

    public GamificationServiceImpl(XpTransactionRepository xpTransactionRepository,
                                   AchievementRepository achievementRepository,
                                   UserAchievementRepository userAchievementRepository,
                                   UserRepository userRepository,
                                   UserSettingsRepository userSettingsRepository,
                                   QuestionRepository questionRepository,
                                   UserQuestionProgressRepository progressRepository,
                                   ChallengeDayQuestionRepository challengeDayQuestionRepository,
                                   DailyActivityRepository dailyActivityRepository,
                                   RevisionRecordRepository revisionRecordRepository,
                                   UserActivityLogService userActivityLogService) {
        this.xpTransactionRepository = xpTransactionRepository;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.questionRepository = questionRepository;
        this.progressRepository = progressRepository;
        this.challengeDayQuestionRepository = challengeDayQuestionRepository;
        this.dailyActivityRepository = dailyActivityRepository;
        this.revisionRecordRepository = revisionRecordRepository;
        this.userActivityLogService = userActivityLogService;
    }

    // =========================================================================
    // PART 1 – XP TRANSACTION SYSTEM
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public XpResponse getXp(Long userId) {
        int totalXp = xpTransactionRepository.sumAmountByUserId(userId);
        return calculateLevel(totalXp);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<XpTransactionResponse> getXpHistory(Long userId, XpTransactionType type, Pageable pageable) {
        Page<XpTransaction> page;
        if (type != null) {
            page = xpTransactionRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type, pageable);
        } else {
            page = xpTransactionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }

        return page.map(t -> new XpTransactionResponse(
                t.getId(),
                t.getType().getValue(),
                t.getAmount(),
                t.getDescription(),
                t.getQuestion() != null ? t.getQuestion().getId() : null,
                t.getChallengeDay(),
                t.getCreatedAt()
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public XpSummaryResponse getXpSummary(Long userId) {
        int totalXp = xpTransactionRepository.sumAmountByUserId(userId);
        XpResponse level = calculateLevel(totalXp);
        long totalTransactions = xpTransactionRepository.countByUserId(userId);
        int questionXp = xpTransactionRepository.sumAmountByUserIdAndType(userId, XpTransactionType.QUESTION);
        int bonusXp = Math.max(0, totalXp - questionXp);

        LocalDate today = getUserToday(userId);
        int todayXp = dailyActivityRepository.findByUserIdAndActivityDate(userId, today)
                .map(DailyActivity::getXpEarned)
                .orElse(0);

        return new XpSummaryResponse(
                totalXp,
                level.currentLevel(),
                level.levelName(),
                totalTransactions,
                questionXp,
                bonusXp,
                todayXp
        );
    }

    @Override
    public XpTransaction awardXp(Long userId, XpTransactionType type, int amount, String description,
                                 Integer questionId, Integer challengeDay, String dedupKey) {
        if (amount < 0) {
            throw new IllegalArgumentException("XP amount cannot be negative");
        }

        // Check for deduplication key
        if (dedupKey != null && xpTransactionRepository.existsByUserIdAndDedupKey(userId, dedupKey)) {
            log.info("Duplicate XP award skipped for user {} with dedupKey: {}", userId, dedupKey);
            return xpTransactionRepository.findByUserIdAndDedupKey(userId, dedupKey).orElse(null);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        Question question = null;
        if (questionId != null) {
            question = questionRepository.findById(questionId).orElse(null);
        }

        String id = "xp-" + UUID.randomUUID().toString();
        XpTransaction tx = new XpTransaction(id, user, type, amount, description, question, challengeDay, dedupKey);

        XpTransaction saved = xpTransactionRepository.save(tx);

        // Update today's daily_activity xp_earned
        LocalDate today = getUserToday(userId);
        DailyActivity daily = dailyActivityRepository.findByUserIdAndActivityDate(userId, today)
                .orElseGet(() -> new DailyActivity(user, today));
        daily.setXpEarned(daily.getXpEarned() + amount);
        dailyActivityRepository.save(daily);

        log.info("Awarded {} XP ({}) to user {} with dedupKey: {}", amount, type, userId, dedupKey);
        return saved;
    }

    private XpResponse calculateLevel(int totalXp) {
        LevelInfo current = LEVELS.get(0);
        for (LevelInfo l : LEVELS) {
            if (totalXp >= l.minXp) {
                current = l;
            } else {
                break;
            }
        }

        int currIndex = LEVELS.indexOf(current);
        LevelInfo next = (currIndex + 1 < LEVELS.size()) ? LEVELS.get(currIndex + 1) : null;

        int xpInLevel = totalXp - current.minXp;
        int xpForNext = next != null ? next.minXp - current.minXp : 0;
        double progress = next != null
                ? Math.min(1.0, Math.round(((double) xpInLevel / xpForNext) * 1000.0) / 1000.0)
                : 1.0;

        return new XpResponse(
                totalXp,
                current.level,
                current.name,
                xpInLevel,
                xpForNext,
                progress,
                next != null ? next.level : null,
                next != null ? next.name : null
        );
    }

    // =========================================================================
    // PART 2 – ACHIEVEMENT SYSTEM
    // =========================================================================

    @Override
    public List<AchievementResponse> getAchievements(Long userId) {
        // Automatically check and unlock achievements before returning
        checkAndUnlockAchievements(userId);

        List<Achievement> all = achievementRepository.findAllByOrderByDisplayOrderAsc();
        Map<String, UserAchievement> userMap = userAchievementRepository.findByUserIdWithAchievement(userId).stream()
                .collect(Collectors.toMap(ua -> ua.getAchievement().getId(), ua -> ua));

        ProgressSnapshot snapshot = buildProgressSnapshot(userId);

        return all.stream()
                .map(a -> mapToAchievementResponse(a, userMap.get(a.getId()), snapshot))
                .toList();
    }

    @Override
    public List<AchievementResponse> getUnlockedAchievements(Long userId) {
        return getAchievements(userId).stream()
                .filter(AchievementResponse::unlocked)
                .toList();
    }

    @Override
    public List<AchievementResponse> getLockedAchievements(Long userId) {
        return getAchievements(userId).stream()
                .filter(a -> !a.unlocked())
                .toList();
    }

    @Override
    public AchievementSummaryResponse getAchievementSummary(Long userId) {
        List<AchievementResponse> list = getAchievements(userId);
        int total = list.size();
        int unlocked = (int) list.stream().filter(AchievementResponse::unlocked).count();
        int locked = total - unlocked;
        double percentage = total > 0 ? Math.round(((double) unlocked / total) * 1000.0) / 10.0 : 0.0;

        int totalXp = list.stream()
                .filter(AchievementResponse::unlocked)
                .mapToInt(AchievementResponse::xpReward)
                .sum();

        return new AchievementSummaryResponse(total, unlocked, locked, percentage, totalXp);
    }

    @Override
    public List<AchievementResponse> checkAndUnlockAchievements(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        List<Achievement> allAchievements = achievementRepository.findAllByOrderByDisplayOrderAsc();
        Set<String> unlockedIds = userAchievementRepository.findByIdUserId(userId).stream()
                .map(ua -> ua.getId().getAchievementId())
                .collect(Collectors.toSet());

        ProgressSnapshot snapshot = buildProgressSnapshot(userId);
        List<AchievementResponse> newlyUnlocked = new ArrayList<>();

        for (Achievement a : allAchievements) {
            if (unlockedIds.contains(a.getId())) {
                continue;
            }

            boolean eligible = evaluateCriteria(a.getId(), snapshot);
            if (eligible) {
                UserAchievement ua = new UserAchievement(user, a, Instant.now());
                userAchievementRepository.save(ua);
                unlockedIds.add(a.getId());

                // Award XP reward exactly once using idempotency key
                String dedupKey = "ach-" + a.getId();
                awardXp(userId, XpTransactionType.ACHIEVEMENT, a.getXpReward(),
                        "Unlocked achievement: " + a.getName(), null, null, dedupKey);

                // Log activity
                userActivityLogService.logActivity(userId, ActivityType.ACHIEVEMENT,
                        "Unlocked achievement: " + a.getName(), null, a.getId());

                log.info("Unlocked achievement '{}' for user {}", a.getId(), userId);
                newlyUnlocked.add(mapToAchievementResponse(a, ua, snapshot));
            }
        }

        return newlyUnlocked;
    }

    private boolean evaluateCriteria(String achievementId, ProgressSnapshot snapshot) {
        return switch (achievementId) {
            case "first-blood" -> snapshot.totalSolved() >= 1;
            case "perfect-day" -> snapshot.hasAnyCompletedChallengeDay();
            case "seven-day-warrior" -> snapshot.maxStreak() >= 7 || snapshot.currentStreak() >= 7;
            case "speed-runner" -> snapshot.isDailyTargetMet() || snapshot.hasAnyCompletedChallengeDay();
            case "hard-mode" -> snapshot.hardSolved() >= 5;
            case "array-conqueror" -> snapshot.arrayTotal() > 0 && snapshot.arraySolved() >= snapshot.arrayTotal();
            case "halfway-hero" -> snapshot.totalSolved() >= 90;
            case "revision-champion" -> snapshot.completedRevisions() >= 20;
            case "dsa-master" -> snapshot.totalSolved() >= 180;
            default -> false;
        };
    }

    private AchievementResponse mapToAchievementResponse(Achievement a, UserAchievement ua, ProgressSnapshot snapshot) {
        boolean unlocked = ua != null;
        Instant unlockedAt = ua != null ? ua.getUnlockedAt() : null;

        int target;
        int current;

        switch (a.getId()) {
            case "first-blood" -> {
                target = 1;
                current = (int) Math.min(1, snapshot.totalSolved());
            }
            case "perfect-day" -> {
                target = 1;
                current = snapshot.hasAnyCompletedChallengeDay() ? 1 : 0;
            }
            case "seven-day-warrior" -> {
                target = 7;
                current = Math.min(7, Math.max(snapshot.currentStreak(), snapshot.maxStreak()));
            }
            case "speed-runner" -> {
                target = 1;
                current = (snapshot.isDailyTargetMet() || snapshot.hasAnyCompletedChallengeDay()) ? 1 : 0;
            }
            case "hard-mode" -> {
                target = 5;
                current = (int) Math.min(5, snapshot.hardSolved());
            }
            case "array-conqueror" -> {
                target = (int) snapshot.arrayTotal();
                current = (int) Math.min(snapshot.arrayTotal(), snapshot.arraySolved());
            }
            case "halfway-hero" -> {
                target = 90;
                current = (int) Math.min(90, snapshot.totalSolved());
            }
            case "revision-champion" -> {
                target = 20;
                current = (int) Math.min(20, snapshot.completedRevisions());
            }
            case "dsa-master" -> {
                target = 180;
                current = (int) Math.min(180, snapshot.totalSolved());
            }
            default -> {
                target = 1;
                current = unlocked ? 1 : 0;
            }
        }

        double percentage = target > 0
                ? Math.min(100.0, Math.round(((double) current / target) * 1000.0) / 10.0)
                : 0.0;

        return new AchievementResponse(
                a.getId(),
                a.getName(),
                a.getDescription(),
                a.getBadgeIcon(),
                a.getColorHex(),
                a.getXpReward(),
                a.getCriteria(),
                a.getDisplayOrder(),
                unlocked,
                unlockedAt,
                current,
                target,
                percentage
        );
    }

    private record ProgressSnapshot(
            long totalSolved,
            long hardSolved,
            long arraySolved,
            long arrayTotal,
            long completedRevisions,
            int currentStreak,
            int maxStreak,
            boolean isDailyTargetMet,
            boolean hasAnyCompletedChallengeDay
    ) {}

    private ProgressSnapshot buildProgressSnapshot(Long userId) {
        long totalSolved = progressRepository.countByUserIdAndStatus(userId, ProgressStatus.DONE);
        long hardSolved = progressRepository.countByUserIdAndStatusAndDifficulty(
                userId, ProgressStatus.DONE, Question.Difficulty.Hard);

        long arrayTotal = questionRepository.countByTopicId(1); // 1 = Arrays
        long arraySolved = progressRepository.countByUserIdAndStatusAndTopicId(
                userId, ProgressStatus.DONE, 1);

        long completedRevisions = revisionRecordRepository.countByUserIdAndStatus(userId, RevisionStatus.COMPLETED);

        LocalDate today = getUserToday(userId);
        List<LocalDate> activeDates = dailyActivityRepository.findActiveDatesByUserId(userId);
        int currentStreak = calculateCurrentStreak(activeDates, today);
        int maxStreak = calculateMaxStreak(activeDates);

        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        int dailyGoal = settings != null ? settings.getDailyGoal() : 6;
        int todaySolved = dailyActivityRepository.findByUserIdAndActivityDate(userId, today)
                .map(DailyActivity::getQuestionsCompleted)
                .orElse(0);
        boolean isDailyTargetMet = todaySolved >= dailyGoal && dailyGoal > 0;

        // Check if user has completed all 6 questions of any challenge day
        boolean hasAnyCompletedChallengeDay = checkAnyCompletedChallengeDay(userId);

        return new ProgressSnapshot(
                totalSolved,
                hardSolved,
                arraySolved,
                arrayTotal,
                completedRevisions,
                currentStreak,
                maxStreak,
                isDailyTargetMet,
                hasAnyCompletedChallengeDay
        );
    }

    private boolean checkAnyCompletedChallengeDay(Long userId) {
        List<ChallengeDayQuestion> all = challengeDayQuestionRepository.findAllWithQuestion();
        Map<Integer, UserQuestionProgress> progressMap = progressRepository.findByUserIdOrderByQuestionIdAsc(userId).stream()
                .collect(Collectors.toMap(p -> p.getQuestion().getId(), p -> p));

        Map<Integer, List<ChallengeDayQuestion>> grouped = all.stream()
                .collect(Collectors.groupingBy(cdq -> cdq.getChallengeDay().getDayNumber()));

        for (List<ChallengeDayQuestion> dayQuestions : grouped.values()) {
            if (!dayQuestions.isEmpty()) {
                boolean allDone = dayQuestions.stream()
                        .allMatch(cdq -> {
                            UserQuestionProgress p = progressMap.get(cdq.getQuestion().getId());
                            return p != null && p.getStatus() == ProgressStatus.DONE;
                        });
                if (allDone) {
                    return true;
                }
            }
        }
        return false;
    }

    // =========================================================================
    // PART 3 – STREAK SYSTEM
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public StreakResponse getStreak(Long userId) {
        LocalDate today = getUserToday(userId);
        List<LocalDate> activeDates = dailyActivityRepository.findActiveDatesByUserId(userId);
        int currentStreak = calculateCurrentStreak(activeDates, today);
        int maxStreak = calculateMaxStreak(activeDates);

        LocalDate lastActiveDate = !activeDates.isEmpty() ? activeDates.get(0) : null;

        int todayQuestions = dailyActivityRepository.findByUserIdAndActivityDate(userId, today)
                .map(DailyActivity::getQuestionsCompleted)
                .orElse(0);

        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        int dailyGoal = settings != null ? settings.getDailyGoal() : 6;
        long totalActiveDays = dailyActivityRepository.countActiveDaysByUserId(userId);

        return new StreakResponse(
                currentStreak,
                maxStreak,
                lastActiveDate,
                todayQuestions > 0,
                todayQuestions,
                dailyGoal,
                totalActiveDays
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<StreakHistoryItemResponse> getStreakHistory(Long userId) {
        return dailyActivityRepository.findByUserIdOrderByActivityDateDesc(userId).stream()
                .map(d -> new StreakHistoryItemResponse(
                        d.getActivityDate(),
                        d.getQuestionsCompleted(),
                        d.getXpEarned()
                ))
                .toList();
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

    // =========================================================================
    // PART 5 – EVENT HOOKS & REWARD RULES
    // =========================================================================

    @Override
    public void onQuestionCompleted(Long userId, Integer questionId) {
        Question question = questionRepository.findById(questionId).orElse(null);
        if (question == null) return;

        // 1. Award question XP (Easy: 10, Medium: 20, Hard: 30)
        int xp = switch (question.getDifficulty()) {
            case Easy -> 10;
            case Medium -> 20;
            case Hard -> 30;
        };

        String qDedup = "q-" + questionId;
        awardXp(userId, XpTransactionType.QUESTION, xp,
                "Completed question #" + questionId + " (" + question.getDifficulty() + ")",
                questionId, null, qDedup);

        // 2. Log activity
        userActivityLogService.logActivity(userId, ActivityType.STATUS_CHANGE,
                "Completed question #" + questionId + ": " + question.getProblem(),
                questionId, null);

        // 3. Check challenge days completed
        List<ChallengeDayQuestion> cdqs = challengeDayQuestionRepository.findByQuestionId(questionId);
        if (cdqs != null && !cdqs.isEmpty()) {
            for (ChallengeDayQuestion cdq : cdqs) {
                int dayNumber = cdq.getChallengeDay().getDayNumber();
                List<ChallengeDayQuestion> dayQuestions = challengeDayQuestionRepository.findByDayNumberWithQuestion(dayNumber);
                boolean dayAllDone = dayQuestions.stream().allMatch(dq -> {
                    Optional<UserQuestionProgress> p = progressRepository.findByUserIdAndQuestionId(userId, dq.getQuestion().getId());
                    return p.isPresent() && p.get().getStatus() == ProgressStatus.DONE;
                });

                if (dayAllDone) {
                    String dayDedup = "challenge-day-" + dayNumber;
                    awardXp(userId, XpTransactionType.DAILY_BONUS, 50,
                            "Completed all Day " + dayNumber + " missions!",
                            null, dayNumber, dayDedup);
                    userActivityLogService.logActivity(userId, ActivityType.STATUS_CHANGE,
                            "Completed Day " + dayNumber + " challenge!", null, null);
                }
            }
        }

        // 4. Check milestones (90 questions -> 200 XP, 180 questions -> 500 XP)
        long totalSolved = progressRepository.countByUserIdAndStatus(userId, ProgressStatus.DONE);
        if (totalSolved >= 90) {
            awardXp(userId, XpTransactionType.MILESTONE, 200,
                    "Halfway milestone reached! 90 questions completed!",
                    null, null, "milestone-90");
        }
        if (totalSolved >= 180) {
            awardXp(userId, XpTransactionType.MILESTONE, 500,
                    "All 180 questions completed! DSA Master!",
                    null, null, "milestone-180");
        }

        // 5. Check and unlock achievements
        checkAndUnlockAchievements(userId);
    }

    @Override
    public void onRevisionCompleted(Long userId, String revisionId) {
        userActivityLogService.logActivity(userId, ActivityType.REVISION,
                "Completed a revision session", null, null);

        // Check for revision-champion achievement
        checkAndUnlockAchievements(userId);
    }

    private LocalDate getUserToday(Long userId) {
        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        if (settings == null || settings.getTimezone() == null || settings.getTimezone().trim().isEmpty()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.now(ZoneId.of(settings.getTimezone().trim()));
        } catch (Exception e) {
            return LocalDate.now();
        }
    }
}
