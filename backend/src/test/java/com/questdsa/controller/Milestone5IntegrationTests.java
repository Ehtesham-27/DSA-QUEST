package com.questdsa.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.CreateRevisionRequest;
import com.questdsa.dto.StartFocusSessionRequest;
import com.questdsa.dto.UpdateQuestionStatusRequest;
import com.questdsa.entity.*;
import com.questdsa.repository.*;
import com.questdsa.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class Milestone5IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private UserQuestionProgressRepository progressRepository;

    @Autowired
    private UserSettingsRepository userSettingsRepository;

    @Autowired
    private XpTransactionRepository xpTransactionRepository;

    @Autowired
    private AchievementRepository achievementRepository;

    @Autowired
    private UserAchievementRepository userAchievementRepository;

    @Autowired
    private DailyActivityRepository dailyActivityRepository;

    @Autowired
    private FocusSessionRepository focusSessionRepository;

    @Autowired
    private RevisionRecordRepository revisionRecordRepository;

    @Autowired
    private UserActivityLogRepository userActivityLogRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanUpTestUsers() {
        jdbcTemplate.update("DELETE FROM user_activity_log WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM user_achievements WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM xp_transactions WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM revision_records WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM focus_sessions WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM daily_activity WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM user_question_progress WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM user_settings WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm5_test_%')");
        jdbcTemplate.update("DELETE FROM users WHERE username LIKE 'm5_test_%'");
    }

    private record TestUserAuth(User user, String token) {}

    private TestUserAuth createTestUser(String username, String email) {
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER", "Standard User")));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName("Milestone 5 Test " + username);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setRoles(Set.of(userRole));
        user.setEnabled(true);
        user = userRepository.save(user);

        jdbcTemplate.update(
                "INSERT INTO user_settings (user_id, theme, sound_effects, reduced_motion, notifications, timezone, daily_goal) VALUES (?, 'light', 1, 0, 1, ?, 6)",
                user.getId(),
                ZoneId.systemDefault().getId()
        );

        String token = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), Set.of("ROLE_USER"));
        return new TestUserAuth(user, token);
    }

    // =========================================================================
    // PART 1 – XP TRANSACTION SYSTEM TESTS
    // =========================================================================

    @Test
    @DisplayName("01. Award XP for question completion and retrieve total XP")
    void test01_awardXpForQuestionCompletion() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user1", "m5_user1@questdsa.com");

        // Question 1 is Easy -> awards 10 XP
        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        // First question solved also triggers 'first-blood' achievement (+50 XP)
        // Total XP should be 10 (question) + 50 (first-blood) = 60 XP
        mockMvc.perform(get("/api/gamification/xp")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalXp", is(60)))
                .andExpect(jsonPath("$.data.currentLevel", is(1)))
                .andExpect(jsonPath("$.data.levelName", is("Beginner")))
                .andExpect(jsonPath("$.data.nextLevel", is(2)))
                .andExpect(jsonPath("$.data.nextLevelName", is("Explorer")));
    }

    @Test
    @DisplayName("02. Retrieve XP history and verify pagination")
    void test02_retrieveXpHistory() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user2", "m5_user2@questdsa.com");

        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/gamification/xp/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", not(empty())))
                .andExpect(jsonPath("$.data.content[0].type", notNullValue()))
                .andExpect(jsonPath("$.data.content[0].amount", greaterThan(0)));
    }

    @Test
    @DisplayName("03. Retrieve XP summary breakdown")
    void test03_retrieveXpSummary() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user3", "m5_user3@questdsa.com");

        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/gamification/xp/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalXp", is(60)))
                .andExpect(jsonPath("$.data.questionXp", is(10)))
                .andExpect(jsonPath("$.data.bonusXp", is(50)))
                .andExpect(jsonPath("$.data.todayXp", is(60)))
                .andExpect(jsonPath("$.data.totalTransactions", is(2)));
    }

    @Test
    @DisplayName("04. Prevent duplicate XP transactions on question status re-update")
    void test04_preventDuplicateXp() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user4", "m5_user4@questdsa.com");

        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        // Call again with DONE -> duplicate must be prevented
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        // Unmark to IN_PROGRESS then mark DONE again -> XP was already earned for Q1
        UpdateQuestionStatusRequest inProgReq = new UpdateQuestionStatusRequest(ProgressStatus.IN_PROGRESS);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inProgReq)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        // Verify total question transactions is still 1 for question 1
        long qCount = xpTransactionRepository.countByUserId(auth.user().getId());
        assertThat(qCount).isEqualTo(2); // 1 for question + 1 for first-blood achievement
    }

    @Test
    @DisplayName("05. Filter XP history by transaction type")
    void test05_filterXpHistoryByType() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user5", "m5_user5@questdsa.com");

        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/gamification/xp/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("type", "question"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].type", is("question")))
                .andExpect(jsonPath("$.data.content[0].amount", is(10)));

        mockMvc.perform(get("/api/gamification/xp/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("type", "achievement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].type", is("achievement")))
                .andExpect(jsonPath("$.data.content[0].amount", is(50)));
    }

    // =========================================================================
    // PART 2 – ACHIEVEMENT SYSTEM TESTS
    // =========================================================================

    @Test
    @DisplayName("06. Retrieve all nine achievements with metadata")
    void test06_retrieveAllAchievements() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user6", "m5_user6@questdsa.com");

        mockMvc.perform(get("/api/gamification/achievements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(9)))
                .andExpect(jsonPath("$.data[0].id", is("first-blood")))
                .andExpect(jsonPath("$.data[0].name", is("First Blood")))
                .andExpect(jsonPath("$.data[0].badgeIcon", is("Swords")))
                .andExpect(jsonPath("$.data[0].colorHex", is("#F2B8A8")))
                .andExpect(jsonPath("$.data[0].xpReward", is(50)))
                .andExpect(jsonPath("$.data[0].unlocked", is(false)));
    }

    @Test
    @DisplayName("07. Automatically unlock First Blood upon completing first question")
    void test07_unlockFirstBlood() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user7", "m5_user7@questdsa.com");

        // Solve 1 question
        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        // Check unlocked achievements
        mockMvc.perform(get("/api/gamification/achievements/unlocked")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].id", is("first-blood")))
                .andExpect(jsonPath("$.data[0].unlocked", is(true)))
                .andExpect(jsonPath("$.data[0].unlockedAt", notNullValue()));

        // Check summary
        mockMvc.perform(get("/api/gamification/achievements/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalAchievements", is(9)))
                .andExpect(jsonPath("$.data.unlockedCount", is(1)))
                .andExpect(jsonPath("$.data.lockedCount", is(8)))
                .andExpect(jsonPath("$.data.totalXpEarned", is(50)));
    }

    @Test
    @DisplayName("08. Prevent duplicate achievement unlock and duplicate XP award")
    void test08_preventDuplicateAchievementUnlock() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user8", "m5_user8@questdsa.com");

        UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        // Call achievements multiple times
        mockMvc.perform(get("/api/gamification/achievements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/gamification/achievements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        // Exactly one user_achievement record for first-blood
        assertThat(userAchievementRepository.countByIdUserId(auth.user().getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("09. Unlock Hard Mode achievement when 5 hard questions are completed")
    void test09_unlockHardMode() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user9", "m5_user9@questdsa.com");

        List<Question> hardQuestions = questionRepository.findByDifficultyOrderByIdAsc(Question.Difficulty.Hard);
        assertThat(hardQuestions.size()).isGreaterThanOrEqualTo(5);

        for (int i = 0; i < 5; i++) {
            UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + hardQuestions.get(i).getId() + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/gamification/achievements/unlocked")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem("hard-mode")));
    }

    @Test
    @DisplayName("10. Unlock Revision Champion achievement after 20 completed revisions")
    void test10_unlockRevisionChampion() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user10", "m5_user10@questdsa.com");

        // Insert and complete 20 revisions
        for (int i = 1; i <= 20; i++) {
            RevisionRecord record = new RevisionRecord(
                    "m5-rev-" + i,
                    auth.user(),
                    questionRepository.findById(i).orElseThrow(),
                    RevisionStatus.COMPLETED,
                    LocalDate.now()
            );
            record.setCompletedDate(Instant.now());
            record.setMistakes("Mistake " + i);
            record.setCorrectApproach("Approach " + i);
            record.setAttemptCount(1);
            revisionRecordRepository.save(record);
        }

        mockMvc.perform(get("/api/gamification/achievements/unlocked")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem("revision-champion")));
    }

    @Test
    @DisplayName("11. Unlock Array Conqueror achievement when all 15 Array questions are completed")
    void test11_unlockArrayConqueror() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user11", "m5_user11@questdsa.com");

        List<Question> arrayQuestions = questionRepository.findByTopicIdOrderByIdAsc(1);
        assertThat(arrayQuestions).isNotEmpty();

        for (Question q : arrayQuestions) {
            UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + q.getId() + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/gamification/achievements/unlocked")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem("array-conqueror")));
    }

    @Test
    @DisplayName("12. Retrieve locked achievements with progress")
    void test12_retrieveLockedAchievementsWithProgress() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user12", "m5_user12@questdsa.com");

        mockMvc.perform(get("/api/gamification/achievements/locked")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(9)))
                .andExpect(jsonPath("$.data[0].unlocked", is(false)))
                .andExpect(jsonPath("$.data[0].currentProgress", is(0)));
    }

    // =========================================================================
    // PART 3 – STREAK SYSTEM TESTS
    // =========================================================================

    @Test
    @DisplayName("13. Calculate current streak and longest streak")
    void test13_calculateCurrentAndLongestStreak() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user13", "m5_user13@questdsa.com");
        LocalDate today = LocalDate.now();

        // 3 consecutive days
        DailyActivity d1 = new DailyActivity(auth.user(), today.minusDays(2));
        d1.setQuestionsCompleted(2);
        DailyActivity d2 = new DailyActivity(auth.user(), today.minusDays(1));
        d2.setQuestionsCompleted(3);
        DailyActivity d3 = new DailyActivity(auth.user(), today);
        d3.setQuestionsCompleted(4);
        dailyActivityRepository.saveAll(List.of(d1, d2, d3));

        mockMvc.perform(get("/api/gamification/streak")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentStreak", is(3)))
                .andExpect(jsonPath("$.data.longestStreak", is(3)))
                .andExpect(jsonPath("$.data.todayCompleted", is(true)))
                .andExpect(jsonPath("$.data.todayQuestionsCompleted", is(4)))
                .andExpect(jsonPath("$.data.totalActiveDays", is(3)));
    }

    @Test
    @DisplayName("14. Inactive day breaks current streak but preserves longest streak")
    void test14_inactiveDayBreaksStreak() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user14", "m5_user14@questdsa.com");
        LocalDate today = LocalDate.now();

        // 2 consecutive days, then a gap of 2 days
        DailyActivity d1 = new DailyActivity(auth.user(), today.minusDays(4));
        d1.setQuestionsCompleted(3);
        DailyActivity d2 = new DailyActivity(auth.user(), today.minusDays(3));
        d2.setQuestionsCompleted(2);
        dailyActivityRepository.saveAll(List.of(d1, d2));

        mockMvc.perform(get("/api/gamification/streak")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentStreak", is(0)))
                .andExpect(jsonPath("$.data.longestStreak", is(2)))
                .andExpect(jsonPath("$.data.todayCompleted", is(false)));
    }

    @Test
    @DisplayName("15. Retrieve streak history")
    void test15_retrieveStreakHistory() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user15", "m5_user15@questdsa.com");
        LocalDate today = LocalDate.now();

        DailyActivity d1 = new DailyActivity(auth.user(), today.minusDays(1));
        d1.setQuestionsCompleted(2);
        d1.setXpEarned(20);
        dailyActivityRepository.save(d1);

        mockMvc.perform(get("/api/gamification/streak/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].questionsCompleted", is(2)))
                .andExpect(jsonPath("$.data[0].xpEarned", is(20)));
    }

    // =========================================================================
    // PART 4 – ANALYTICS SYSTEM TESTS
    // =========================================================================

    @Test
    @DisplayName("17. Calculate analytics overview")
    void test17_analyticsOverview() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user17", "m5_user17@questdsa.com");

        // Solve 3 questions
        for (int i = 1; i <= 3; i++) {
            UpdateQuestionStatusRequest req = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + i + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/analytics/overview")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalQuestions", is(403)))
                .andExpect(jsonPath("$.data.completedQuestions", is(3)))
                .andExpect(jsonPath("$.data.remainingQuestions", is(400)))
                .andExpect(jsonPath("$.data.completionPercentage", is(0.7)))
                .andExpect(jsonPath("$.data.totalXp", greaterThan(0)));
    }

    @Test
    @DisplayName("18. Retrieve daily analytics")
    void test18_dailyAnalytics() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user18", "m5_user18@questdsa.com");
        LocalDate today = LocalDate.now();

        DailyActivity d = new DailyActivity(auth.user(), today);
        d.setQuestionsCompleted(5);
        d.setXpEarned(60);
        dailyActivityRepository.save(d);

        mockMvc.perform(get("/api/analytics/daily")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("startDate", today.minusDays(5).toString())
                        .param("endDate", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(6)));
    }

    @Test
    @DisplayName("19. Retrieve weekly analytics")
    void test19_weeklyAnalytics() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user19", "m5_user19@questdsa.com");

        mockMvc.perform(get("/api/analytics/weekly")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("weeks", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[0].weekStartDate", notNullValue()));
    }

    @Test
    @DisplayName("20. Retrieve monthly analytics")
    void test20_monthlyAnalytics() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user20", "m5_user20@questdsa.com");

        mockMvc.perform(get("/api/analytics/monthly")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("months", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)))
                .andExpect(jsonPath("$.data[0].yearMonth", notNullValue()));
    }

    @Test
    @DisplayName("21. Retrieve difficulty analytics")
    void test21_difficultyAnalytics() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user21", "m5_user21@questdsa.com");

        mockMvc.perform(get("/api/analytics/difficulty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.easy.total", greaterThan(0)))
                .andExpect(jsonPath("$.data.medium.total", greaterThan(0)))
                .andExpect(jsonPath("$.data.hard.total", greaterThan(0)));
    }

    @Test
    @DisplayName("22. Retrieve topic analytics with strongest and weakest topics")
    void test22_topicAnalytics() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user22", "m5_user22@questdsa.com");

        mockMvc.perform(get("/api/analytics/topics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topics", hasSize(28)))
                .andExpect(jsonPath("$.data.strongestTopic", notNullValue()))
                .andExpect(jsonPath("$.data.weakestTopic", notNullValue()));
    }

    @Test
    @DisplayName("23. Retrieve focus analytics")
    void test23_focusAnalytics() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user23", "m5_user23@questdsa.com");

        // Start and end focus session
        StartFocusSessionRequest startReq = new StartFocusSessionRequest(1, "solve");
        MvcResult startResult = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn();
        String sessionId = objectMapper.readTree(startResult.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/analytics/focus")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSessions", is(1)))
                .andExpect(jsonPath("$.data.dailyFocusTrends", hasSize(1)));
    }

    // =========================================================================
    // PART 6 – ACTIVITY LOG TESTS
    // =========================================================================

    @Test
    @DisplayName("24. Log activity upon question and revision completion")
    void test24_activityLogOnQuestionAndRevision() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user24", "m5_user24@questdsa.com");

        // 1. Solve question
        UpdateQuestionStatusRequest qReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qReq)))
                .andExpect(status().isOk());

        // 2. Complete revision
        CreateRevisionRequest revReq = new CreateRevisionRequest(1, LocalDate.now().plusDays(1), "Mistake", "Correct");
        MvcResult revRes = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revReq)))
                .andExpect(status().isCreated())
                .andReturn();
        String revId = objectMapper.readTree(revRes.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(patch("/api/revisions/" + revId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        // 3. Fetch activity log
        mockMvc.perform(get("/api/activity/log")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", not(empty())))
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(2)));
    }

    @Test
    @DisplayName("25. Filter activity log by activity type")
    void test25_filterActivityLogByType() throws Exception {
        TestUserAuth auth = createTestUser("m5_test_user25", "m5_user25@questdsa.com");

        UpdateQuestionStatusRequest qReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qReq)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/activity/log")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .param("type", "status-change"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].activityType", is("status-change")));
    }

    // =========================================================================
    // PART 7 – SECURITY & DATA ISOLATION TESTS
    // =========================================================================

    @Test
    @DisplayName("26. User A cannot access or see User B's XP")
    void test26_userXpIsolation() throws Exception {
        TestUserAuth userA = createTestUser("m5_test_user26a", "m5_user26a@questdsa.com");
        TestUserAuth userB = createTestUser("m5_test_user26b", "m5_user26b@questdsa.com");

        // User B solves questions and earns XP
        UpdateQuestionStatusRequest qReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qReq)))
                .andExpect(status().isOk());

        // User A's XP must be 0
        mockMvc.perform(get("/api/gamification/xp")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalXp", is(0)));

        // User A's XP history must be empty
        mockMvc.perform(get("/api/gamification/xp/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", empty()));
    }

    @Test
    @DisplayName("27. User A cannot access User B's achievements")
    void test27_userAchievementIsolation() throws Exception {
        TestUserAuth userA = createTestUser("m5_test_user27a", "m5_user27a@questdsa.com");
        TestUserAuth userB = createTestUser("m5_test_user27b", "m5_user27b@questdsa.com");

        // User B unlocks First Blood
        UpdateQuestionStatusRequest qReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qReq)))
                .andExpect(status().isOk());

        // User A must have 0 unlocked achievements
        mockMvc.perform(get("/api/gamification/achievements/unlocked")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", empty()));
    }

    @Test
    @DisplayName("28. User A cannot access User B's analytics")
    void test28_userAnalyticsIsolation() throws Exception {
        TestUserAuth userA = createTestUser("m5_test_user28a", "m5_user28a@questdsa.com");
        TestUserAuth userB = createTestUser("m5_test_user28b", "m5_user28b@questdsa.com");

        // User B completes questions
        UpdateQuestionStatusRequest qReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qReq)))
                .andExpect(status().isOk());

        // User A's completed count must be 0
        mockMvc.perform(get("/api/analytics/overview")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedQuestions", is(0)))
                .andExpect(jsonPath("$.data.totalXp", is(0)));
    }

    @Test
    @DisplayName("29. Unauthenticated requests to gamification and analytics are rejected")
    void test29_unauthenticatedAccessRejected() throws Exception {
        mockMvc.perform(get("/api/gamification/xp"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/gamification/achievements"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/gamification/streak"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/analytics/overview"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/activity/log"))
                .andExpect(status().isUnauthorized());
    }
}
