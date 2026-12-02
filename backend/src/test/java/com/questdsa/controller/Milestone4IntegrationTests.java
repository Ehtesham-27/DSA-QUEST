package com.questdsa.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.*;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class Milestone4IntegrationTests {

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
    private ChallengeDayRepository challengeDayRepository;

    @Autowired
    private ChallengeDayQuestionRepository challengeDayQuestionRepository;

    @Autowired
    private UserQuestionProgressRepository progressRepository;

    @Autowired
    private UserSettingsRepository userSettingsRepository;

    @Autowired
    private RevisionRecordRepository revisionRepository;

    @Autowired
    private FocusSessionRepository focusSessionRepository;

    @Autowired
    private DailyActivityRepository dailyActivityRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanUpTestUsers() {
        jdbcTemplate.update("DELETE FROM revision_records WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM focus_sessions WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM daily_activity WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM user_question_progress WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM user_settings WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm4_test_%')");
        jdbcTemplate.update("DELETE FROM users WHERE username LIKE 'm4_test_%'");
    }

    private record TestUserAuth(User user, String token) {}

    private TestUserAuth createTestUser(String username, String email) {
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER", "Standard User")));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName("Milestone 4 Test " + username);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setRoles(Set.of(userRole));
        user.setEnabled(true);
        user = userRepository.save(user);

        jdbcTemplate.update(
                "INSERT INTO user_settings (user_id, theme, sound_effects, reduced_motion, notifications, timezone, daily_goal) VALUES (?, 'light', 1, 0, 1, ?, 6)",
                user.getId(),
                java.time.ZoneId.systemDefault().getId()
        );

        String token = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), Set.of("ROLE_USER"));
        return new TestUserAuth(user, token);
    }

    // =========================================================================
    // PART 1 & 2: CHALLENGE TESTS (1 to 8)
    // =========================================================================

    @Test
    @DisplayName("1. Fetch all 30 challenge days")
    void test01_fetchAllChallengeDays() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user1", "m4_user1@questdsa.com");

        mockMvc.perform(get("/api/challenge/days")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(30)))
                .andExpect(jsonPath("$.data[0].dayNumber", is(1)))
                .andExpect(jsonPath("$.data[0].targetQuestionsCount", is(6)))
                .andExpect(jsonPath("$.data[29].dayNumber", is(30)));
    }

    @Test
    @DisplayName("2. Fetch a specific challenge day")
    void test02_fetchSpecificChallengeDay() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user2", "m4_user2@questdsa.com");

        mockMvc.perform(get("/api/challenge/days/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.dayNumber", is(1)))
                .andExpect(jsonPath("$.data.title", containsString("Arrays")))
                .andExpect(jsonPath("$.data.questions", hasSize(6)));
    }

    @Test
    @DisplayName("3. Fetch today's challenge")
    void test03_fetchTodayChallenge() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user3", "m4_user3@questdsa.com");

        // When not started
        mockMvc.perform(get("/api/challenge/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.challengeStarted", is(false)));

        // Configure start date as today
        UserSettings settings = userSettingsRepository.findByUserId(auth.user().getId()).orElseThrow();
        settings.setChallengeStartDate(LocalDate.now());
        userSettingsRepository.save(settings);

        mockMvc.perform(get("/api/challenge/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.challengeStarted", is(true)))
                .andExpect(jsonPath("$.data.currentDayNumber", is(1)))
                .andExpect(jsonPath("$.data.day.dayNumber", is(1)));
    }

    @Test
    @DisplayName("4. Verify six questions per day across challenge days")
    void test04_verifySixQuestionsPerDay() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user4", "m4_user4@questdsa.com");

        // Check day 1, 15, and 30
        for (int day : new int[]{1, 15, 30}) {
            mockMvc.perform(get("/api/challenge/days/" + day)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalQuestionsCount", is(6)))
                    .andExpect(jsonPath("$.data.questions", hasSize(6)));
        }
    }

    @Test
    @DisplayName("5. Calculate day completion correctly")
    void test05_calculateDayCompletion() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user5", "m4_user5@questdsa.com");

        // Questions 1 to 6 belong to Day 1
        for (int qId = 1; qId <= 6; qId++) {
            Question q = questionRepository.findById(qId).orElseThrow();
            UserQuestionProgress p = new UserQuestionProgress(auth.user(), q);
            p.setStatus(ProgressStatus.DONE);
            p.setDateSolved(LocalDate.now());
            progressRepository.save(p);
        }

        mockMvc.perform(get("/api/challenge/days/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedQuestionsCount", is(6)))
                .andExpect(jsonPath("$.data.isCompleted", is(true)))
                .andExpect(jsonPath("$.data.status", is("completed")));
    }

    @Test
    @DisplayName("6. Calculate overall challenge completion")
    void test06_calculateOverallChallengeCompletion() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user6", "m4_user6@questdsa.com");

        UserSettings settings = userSettingsRepository.findByUserId(auth.user().getId()).orElseThrow();
        settings.setChallengeStartDate(LocalDate.now());
        userSettingsRepository.save(settings);

        // Complete 12 questions (Day 1 and Day 2)
        for (int qId = 1; qId <= 12; qId++) {
            Question q = questionRepository.findById(qId).orElseThrow();
            UserQuestionProgress p = new UserQuestionProgress(auth.user(), q);
            p.setStatus(ProgressStatus.DONE);
            progressRepository.save(p);
        }

        mockMvc.perform(get("/api/challenge/progress")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalDays", is(30)))
                .andExpect(jsonPath("$.data.completedDays", is(2)))
                .andExpect(jsonPath("$.data.completedQuestions", is(12)))
                .andExpect(jsonPath("$.data.remainingQuestions", is(168)))
                .andExpect(jsonPath("$.data.completionPercentage", is(6.7)));

        mockMvc.perform(get("/api/challenge")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedDays", is(2)))
                .andExpect(jsonPath("$.data.completedQuestions", is(12)));
    }

    @Test
    @DisplayName("7. Update challenge settings")
    void test07_updateChallengeSettings() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user7", "m4_user7@questdsa.com");

        UpdateChallengeSettingsRequest req = new UpdateChallengeSettingsRequest(
                LocalDate.of(2026, 11, 1),
                8
        );

        mockMvc.perform(put("/api/challenge/settings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dailyGoal", is(8)))
                .andExpect(jsonPath("$.data.challengeStartDate", is("2026-11-01")));

        // Fetch settings via GET
        mockMvc.perform(get("/api/challenge/settings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dailyGoal", is(8)))
                .andExpect(jsonPath("$.data.challengeStartDate", is("2026-11-01")));
    }

    @Test
    @DisplayName("8. Handle future challenge dates")
    void test08_handleFutureChallengeDates() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user8", "m4_user8@questdsa.com");

        LocalDate futureDate = LocalDate.now().plusDays(5);
        UserSettings settings = userSettingsRepository.findByUserId(auth.user().getId()).orElseThrow();
        settings.setChallengeStartDate(futureDate);
        userSettingsRepository.save(settings);

        mockMvc.perform(get("/api/challenge/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.challengeStarted", is(false)))
                .andExpect(jsonPath("$.data.message", containsString("is scheduled to start in 5 day(s)")));

        mockMvc.perform(get("/api/challenge/days")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status", is("upcoming")))
                .andExpect(jsonPath("$.data[1].status", is("locked")));
    }

    // =========================================================================
    // PART 3: REVISION TESTS (9 to 15)
    // =========================================================================

    @Test
    @DisplayName("9. Create a revision")
    void test09_createRevision() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user9", "m4_user9@questdsa.com");

        CreateRevisionRequest req = new CreateRevisionRequest(
                1,
                LocalDate.now().plusDays(2),
                "Off-by-one boundary error in nested loops",
                "Use two-pointer technique with start < end"
        );

        mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.questionId", is(1)))
                .andExpect(jsonPath("$.data.status", is("Scheduled")))
                .andExpect(jsonPath("$.data.mistakes", containsString("boundary error")))
                .andExpect(jsonPath("$.data.correctApproach", containsString("two-pointer")));
    }

    @Test
    @DisplayName("10. Fetch today's revisions")
    void test10_fetchTodayRevisions() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user10", "m4_user10@questdsa.com");

        CreateRevisionRequest req = new CreateRevisionRequest(
                2,
                LocalDate.now(),
                "Forgot null check",
                "Check head == null before while loop"
        );

        mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/revisions/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].questionId", is(2)));
    }

    @Test
    @DisplayName("11. Fetch upcoming revisions")
    void test11_fetchUpcomingRevisions() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user11", "m4_user11@questdsa.com");

        CreateRevisionRequest req = new CreateRevisionRequest(
                3,
                LocalDate.now().plusDays(3),
                "Time limit exceeded",
                "Use binary search instead of linear search"
        );

        mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/revisions/upcoming")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].questionId", is(3)));
    }

    @Test
    @DisplayName("12. Update revision notes")
    void test12_updateRevisionNotes() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user12", "m4_user12@questdsa.com");

        CreateRevisionRequest createReq = new CreateRevisionRequest(4, null, "Old mistakes", "Old approach");
        String createRes = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String revisionId = objectMapper.readTree(createRes).path("data").path("id").asText();

        UpdateRevisionRequest updateReq = new UpdateRevisionRequest(
                LocalDate.now().plusDays(1),
                "New revised mistakes: missed edge case 0",
                "New revised approach: add fast path for 0",
                null,
                null
        );

        mockMvc.perform(put("/api/revisions/" + revisionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mistakes", containsString("missed edge case 0")))
                .andExpect(jsonPath("$.data.correctApproach", containsString("fast path for 0")));
    }

    @Test
    @DisplayName("13. Complete a revision")
    void test13_completeRevision() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user13", "m4_user13@questdsa.com");

        CreateRevisionRequest createReq = new CreateRevisionRequest(5, LocalDate.now(), "Stack overflow", "Use iterative approach");
        String createRes = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String revisionId = objectMapper.readTree(createRes).path("data").path("id").asText();

        mockMvc.perform(patch("/api/revisions/" + revisionId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("Completed")))
                .andExpect(jsonPath("$.data.attemptCount", is(1)))
                .andExpect(jsonPath("$.data.completedDate", notNullValue()));
    }

    @Test
    @DisplayName("14. Reject invalid question IDs in revision")
    void test14_rejectInvalidQuestionId() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user14", "m4_user14@questdsa.com");

        CreateRevisionRequest req = new CreateRevisionRequest(99999, LocalDate.now(), "Err", "Fix");

        mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("15. Prevent cross-user revision access")
    void test15_preventCrossUserRevisionAccess() throws Exception {
        TestUserAuth userA = createTestUser("m4_test_user15a", "m4_user15a@questdsa.com");
        TestUserAuth userB = createTestUser("m4_test_user15b", "m4_user15b@questdsa.com");

        // User A creates revision
        CreateRevisionRequest createReq = new CreateRevisionRequest(6, LocalDate.now(), "Mistake A", "Approach A");
        String createRes = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String revisionId = objectMapper.readTree(createRes).path("data").path("id").asText();

        // User B attempts GET
        mockMvc.perform(get("/api/revisions/" + revisionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token()))
                .andExpect(status().isNotFound());

        // User B attempts PUT
        UpdateRevisionRequest updateReq = new UpdateRevisionRequest(null, "Hacked", "Hacked", null, null);
        mockMvc.perform(put("/api/revisions/" + revisionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isNotFound());

        // User B attempts DELETE
        mockMvc.perform(delete("/api/revisions/" + revisionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token()))
                .andExpect(status().isNotFound());
    }

    // =========================================================================
    // PART 4: FOCUS TESTS (16 to 22)
    // =========================================================================

    @Test
    @DisplayName("16. Start a focus session")
    void test16_startFocusSession() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user16", "m4_user16@questdsa.com");

        StartFocusSessionRequest req = new StartFocusSessionRequest(10, "solve");

        mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.questionId", is(10)))
                .andExpect(jsonPath("$.data.sessionType", is("solve")))
                .andExpect(jsonPath("$.data.completed", is(false)))
                .andExpect(jsonPath("$.data.startedAt", notNullValue()));
    }

    @Test
    @DisplayName("17. Finish a focus session")
    void test17_finishFocusSession() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user17", "m4_user17@questdsa.com");

        StartFocusSessionRequest startReq = new StartFocusSessionRequest(11, "solve");
        String startRes = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String sessionId = objectMapper.readTree(startRes).path("data").path("id").asText();

        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completed", is(true)))
                .andExpect(jsonPath("$.data.endedAt", notNullValue()))
                .andExpect(jsonPath("$.data.durationSeconds", greaterThanOrEqualTo(0)));
    }

    @Test
    @DisplayName("18. Calculate duration on the server")
    void test18_calculateDurationOnServer() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user18", "m4_user18@questdsa.com");

        StartFocusSessionRequest startReq = new StartFocusSessionRequest(12, "solve");
        String startRes = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String sessionId = objectMapper.readTree(startRes).path("data").path("id").asText();

        // Delay to allow clock to advance
        Thread.sleep(2000);

        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.durationSeconds", greaterThanOrEqualTo(1)));
    }

    @Test
    @DisplayName("19. Prevent double finishing")
    void test19_preventDoubleFinishing() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user19", "m4_user19@questdsa.com");

        StartFocusSessionRequest startReq = new StartFocusSessionRequest(13, "solve");
        String startRes = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String sessionId = objectMapper.readTree(startRes).path("data").path("id").asText();

        // Finish once
        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        // Attempt finish again -> 400 Bad Request
        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("already finished")));
    }

    @Test
    @DisplayName("20. Fetch focus history")
    void test20_fetchFocusHistory() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user20", "m4_user20@questdsa.com");

        // Start and finish a session
        StartFocusSessionRequest startReq = new StartFocusSessionRequest(14, "solve");
        String startRes = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String sessionId = objectMapper.readTree(startRes).path("data").path("id").asText();

        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/focus/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].id", is(sessionId)));
    }

    @Test
    @DisplayName("21. Calculate focus summary")
    void test21_calculateFocusSummary() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user21", "m4_user21@questdsa.com");

        StartFocusSessionRequest startReq = new StartFocusSessionRequest(15, "solve");
        String startRes = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String sessionId = objectMapper.readTree(startRes).path("data").path("id").asText();

        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/focus/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalFocusSessions", is(1)))
                .andExpect(jsonPath("$.data.completedSessions", is(1)));
    }

    @Test
    @DisplayName("22. Prevent cross-user session access")
    void test22_preventCrossUserSessionAccess() throws Exception {
        TestUserAuth userA = createTestUser("m4_test_user22a", "m4_user22a@questdsa.com");
        TestUserAuth userB = createTestUser("m4_test_user22b", "m4_user22b@questdsa.com");

        StartFocusSessionRequest startReq = new StartFocusSessionRequest(16, "solve");
        String startRes = mockMvc.perform(post("/api/focus/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String sessionId = objectMapper.readTree(startRes).path("data").path("id").asText();

        // User B cannot finish User A's session
        mockMvc.perform(post("/api/focus/" + sessionId + "/finish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token()))
                .andExpect(status().isNotFound());

        // User B's focus history should not include User A's session
        mockMvc.perform(get("/api/focus/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    // =========================================================================
    // PART 5: DAILY ACTIVITY TESTS (23 to 26)
    // =========================================================================

    @Test
    @DisplayName("23. Fetch today's activity")
    void test23_fetchTodayActivity() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user23", "m4_user23@questdsa.com");

        // Before solving any question
        mockMvc.perform(get("/api/activity/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questionsCompleted", is(0)));

        // Solve a question via progress API
        UpdateQuestionStatusRequest statusReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk());

        // Check today's activity is updated
        mockMvc.perform(get("/api/activity/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questionsCompleted", is(1)));
    }

    @Test
    @DisplayName("24. Calculate daily summaries")
    void test24_calculateDailySummaries() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user24", "m4_user24@questdsa.com");

        // Create 3 days of past activity
        LocalDate today = LocalDate.now();
        DailyActivity d1 = new DailyActivity(auth.user(), today.minusDays(2));
        d1.setQuestionsCompleted(3);
        dailyActivityRepository.save(d1);

        DailyActivity d2 = new DailyActivity(auth.user(), today.minusDays(1));
        d2.setQuestionsCompleted(4);
        dailyActivityRepository.save(d2);

        DailyActivity d3 = new DailyActivity(auth.user(), today);
        d3.setQuestionsCompleted(2);
        dailyActivityRepository.save(d3);

        mockMvc.perform(get("/api/activity/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalActiveDays", is(3)))
                .andExpect(jsonPath("$.data.totalQuestionsCompleted", is(9)))
                .andExpect(jsonPath("$.data.currentStreak", is(3)))
                .andExpect(jsonPath("$.data.maxStreak", is(3)))
                .andExpect(jsonPath("$.data.todayQuestionsCompleted", is(2)));
    }

    @Test
    @DisplayName("25. Prevent duplicate activity records")
    void test25_preventDuplicateActivityRecords() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user25", "m4_user25@questdsa.com");

        // Solve 3 questions today
        for (int qId = 1; qId <= 3; qId++) {
            UpdateQuestionStatusRequest statusReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + qId + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(statusReq)))
                    .andExpect(status().isOk());
        }

        // Verify only 1 record exists for today with questionsCompleted = 3
        List<DailyActivity> list = dailyActivityRepository.findByUserIdOrderByActivityDateDesc(auth.user().getId());
        assertThat(list).hasSize(1);
        assertThat(list.get(0).getQuestionsCompleted()).isEqualTo(3);
    }

    @Test
    @DisplayName("26. Verify timezone-based date handling")
    void test26_verifyTimezoneBasedDateHandling() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user26", "m4_user26@questdsa.com");

        // Set timezone to Pacific/Auckland (+12/13) or America/New_York
        UserSettings settings = userSettingsRepository.findByUserId(auth.user().getId()).orElseThrow();
        settings.setTimezone("America/New_York");
        userSettingsRepository.save(settings);

        mockMvc.perform(get("/api/activity/today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activityDate", notNullValue()));
    }

    @Test
    @DisplayName("27. Daily goal validation - only accept frontend supported values [4, 6, 8]")
    void test27_dailyGoalValidation() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user27", "m4_user27@questdsa.com");

        // Valid daily goals: 4, 6, 8
        for (int validGoal : new int[]{4, 6, 8}) {
            UpdateChallengeSettingsRequest req = new UpdateChallengeSettingsRequest(null, validGoal);
            mockMvc.perform(put("/api/challenge/settings")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.dailyGoal", is(validGoal)));
        }

        // Invalid daily goals: 5, 10, -1, 0, 7
        for (int invalidGoal : new int[]{5, 10, -1, 0, 7}) {
            UpdateChallengeSettingsRequest req = new UpdateChallengeSettingsRequest(null, invalidGoal);
            mockMvc.perform(put("/api/challenge/settings")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("28. Focus session concurrency - prevent multiple simultaneous active sessions")
    void test28_focusSessionConcurrency() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user28", "m4_user28@questdsa.com");

        int threadCount = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        StartFocusSessionRequest req = new StartFocusSessionRequest(1, "solve");
        String payload = objectMapper.writeValueAsString(req);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    MvcResult result = mockMvc.perform(post("/api/focus/start")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(payload))
                            .andReturn();
                    int respStatus = result.getResponse().getStatus();
                    if (respStatus == 201) {
                        successCount.incrementAndGet();
                    } else if (respStatus == 400) {
                        failCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        doneLatch.await();
        executor.shutdown();

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failCount.get()).isEqualTo(1);

        // Verify database has exactly 1 active session for this user
        List<FocusSession> active = focusSessionRepository.findActiveSessions(auth.user().getId());
        assertThat(active).hasSize(1);
    }

    @Test
    @DisplayName("29. Revision synchronization - multi-revision handling and flag consistency")
    void test29_revisionSynchronization() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user29", "m4_user29@questdsa.com");

        // 1. Create first revision for question 1
        CreateRevisionRequest req1 = new CreateRevisionRequest(1, LocalDate.now().plusDays(2), "Off by one error", "Binary search bounds");
        MvcResult res1 = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated())
                .andReturn();
        String rev1Id = objectMapper.readTree(res1.getResponse().getContentAsString()).path("data").path("id").asText();

        // Verify marked_for_revision is true in user_question_progress
        UserQuestionProgress progress = progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 1).orElseThrow();
        assertThat(progress.isMarkedForRevision()).isTrue();

        // 2. Create second revision for the same question 1
        CreateRevisionRequest req2 = new CreateRevisionRequest(1, LocalDate.now().plusDays(5), "Second mistake", "Better approach");
        MvcResult res2 = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isCreated())
                .andReturn();
        String rev2Id = objectMapper.readTree(res2.getResponse().getContentAsString()).path("data").path("id").asText();

        // 3. Complete first revision
        mockMvc.perform(patch("/api/revisions/" + rev1Id + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        // Verify marked_for_revision is STILL true because rev2 is still active
        progress = progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 1).orElseThrow();
        assertThat(progress.isMarkedForRevision()).isTrue();

        // 4. Complete second revision
        mockMvc.perform(patch("/api/revisions/" + rev2Id + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());

        // Now both are completed -> marked_for_revision must be false
        progress = progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 1).orElseThrow();
        assertThat(progress.isMarkedForRevision()).isFalse();

        // 5. Create a 3rd revision -> flag becomes true again
        CreateRevisionRequest req3 = new CreateRevisionRequest(1, LocalDate.now().plusDays(3), "Third mistake", "Fresh approach");
        MvcResult res3 = mockMvc.perform(post("/api/revisions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req3)))
                .andExpect(status().isCreated())
                .andReturn();
        String rev3Id = objectMapper.readTree(res3.getResponse().getContentAsString()).path("data").path("id").asText();
        progress = progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 1).orElseThrow();
        assertThat(progress.isMarkedForRevision()).isTrue();

        // 6. Delete the 3rd revision -> flag must be cleared back to false
        mockMvc.perform(delete("/api/revisions/" + rev3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk());
        progress = progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 1).orElseThrow();
        assertThat(progress.isMarkedForRevision()).isFalse();
    }

    @Test
    @DisplayName("30. Daily activity accuracy - status transitions and idempotency")
    void test30_dailyActivityAccuracy() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user30", "m4_user30@questdsa.com");

        // 1. Transition NOT_STARTED -> DONE increments activity to 1
        UpdateQuestionStatusRequest doneReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/10/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doneReq)))
                .andExpect(status().isOk());

        List<DailyActivity> activities = dailyActivityRepository.findByUserIdOrderByActivityDateDesc(auth.user().getId());
        assertThat(activities).hasSize(1);
        assertThat(activities.get(0).getQuestionsCompleted()).isEqualTo(1);

        // 2. Repeated update DONE -> DONE does NOT duplicate increment
        mockMvc.perform(patch("/api/progress/10/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doneReq)))
                .andExpect(status().isOk());

        activities = dailyActivityRepository.findByUserIdOrderByActivityDateDesc(auth.user().getId());
        assertThat(activities).hasSize(1);
        assertThat(activities.get(0).getQuestionsCompleted()).isEqualTo(1);

        // 3. Transition DONE -> IN_PROGRESS decrements activity to 0
        UpdateQuestionStatusRequest inProgReq = new UpdateQuestionStatusRequest(ProgressStatus.IN_PROGRESS);
        mockMvc.perform(patch("/api/progress/10/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inProgReq)))
                .andExpect(status().isOk());

        activities = dailyActivityRepository.findByUserIdOrderByActivityDateDesc(auth.user().getId());
        assertThat(activities).hasSize(1);
        assertThat(activities.get(0).getQuestionsCompleted()).isEqualTo(0);

        // 4. Transition IN_PROGRESS -> DONE increments back to 1
        mockMvc.perform(patch("/api/progress/10/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doneReq)))
                .andExpect(status().isOk());

        activities = dailyActivityRepository.findByUserIdOrderByActivityDateDesc(auth.user().getId());
        assertThat(activities).hasSize(1);
        assertThat(activities.get(0).getQuestionsCompleted()).isEqualTo(1);
    }

    @Test
    @DisplayName("31. Challenge status logic for skipped days - missed, active, upcoming, completed, locked")
    void test31_challengeStatusSkippedDays() throws Exception {
        TestUserAuth auth = createTestUser("m4_test_user31", "m4_user31@questdsa.com");

        // Set challenge start date to 3 days ago, so today is Day 4
        LocalDate startDate = LocalDate.now().minusDays(3);
        UserSettings settings = userSettingsRepository.findByUserId(auth.user().getId()).orElseThrow();
        settings.setChallengeStartDate(startDate);
        userSettingsRepository.save(settings);

        // Day 1 has 6 questions (IDs 1-6). Solve all 6 -> Day 1 should be "completed"
        for (int qId = 1; qId <= 6; qId++) {
            UpdateQuestionStatusRequest doneReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + qId + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(doneReq)))
                    .andExpect(status().isOk());
        }

        // Day 2 has 6 questions (IDs 7-12). Leave all 0 solved -> Day 2 should be "missed"

        // Day 3 has 6 questions (IDs 13-18). Solve 2 questions -> Day 3 should be "active" (partially completed past day)
        for (int qId = 13; qId <= 14; qId++) {
            UpdateQuestionStatusRequest doneReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + qId + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(doneReq)))
                    .andExpect(status().isOk());
        }

        // Day 4 (Today): 0 solved -> Day 4 should be "active"
        // Day 5 (Tomorrow): 0 solved -> Day 5 should be "upcoming"
        // Day 6+: 0 solved -> Day 6 should be "locked"

        mockMvc.perform(get("/api/challenge/days/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("completed")))
                .andExpect(jsonPath("$.data.isCompleted", is(true)));

        mockMvc.perform(get("/api/challenge/days/2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("missed")))
                .andExpect(jsonPath("$.data.isCompleted", is(false)));

        mockMvc.perform(get("/api/challenge/days/3")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("active")))
                .andExpect(jsonPath("$.data.completedQuestionsCount", is(2)))
                .andExpect(jsonPath("$.data.isCompleted", is(false)));

        mockMvc.perform(get("/api/challenge/days/4")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("active")))
                .andExpect(jsonPath("$.data.isCompleted", is(false)));

        mockMvc.perform(get("/api/challenge/days/5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("upcoming")))
                .andExpect(jsonPath("$.data.isCompleted", is(false)));

        mockMvc.perform(get("/api/challenge/days/6")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("locked")))
                .andExpect(jsonPath("$.data.isCompleted", is(false)));

        // If user now solves all questions for Day 2 (IDs 7-12)
        for (int qId = 7; qId <= 12; qId++) {
            UpdateQuestionStatusRequest doneReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
            mockMvc.perform(patch("/api/progress/" + qId + "/status")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(doneReq)))
                    .andExpect(status().isOk());
        }

        // Verify Day 2 status now changes from "missed" to "completed"
        mockMvc.perform(get("/api/challenge/days/2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("completed")))
                .andExpect(jsonPath("$.data.isCompleted", is(true)));
    }
}
