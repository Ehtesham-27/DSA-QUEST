package com.questdsa.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.ToggleFlagRequest;
import com.questdsa.dto.UpdateNotesRequest;
import com.questdsa.dto.UpdateQuestionProgressRequest;
import com.questdsa.dto.UpdateQuestionStatusRequest;
import com.questdsa.entity.ProgressStatus;
import com.questdsa.entity.Role;
import com.questdsa.entity.User;
import com.questdsa.entity.UserQuestionProgress;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.RoleRepository;
import com.questdsa.repository.TopicRepository;
import com.questdsa.repository.UserQuestionProgressRepository;
import com.questdsa.repository.UserRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class QuestionProgressIntegrationTests {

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
    private TopicRepository topicRepository;

    @Autowired
    private UserQuestionProgressRepository progressRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanUpTestUsers() {
        jdbcTemplate.update("DELETE FROM user_question_progress WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm3_test_%')");
        jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm3_test_%')");
        jdbcTemplate.update("DELETE FROM user_settings WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm3_test_%')");
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'm3_test_%')");
        jdbcTemplate.update("DELETE FROM users WHERE username LIKE 'm3_test_%'");
    }

    private record TestUserAuth(User user, String token) {}

    private TestUserAuth createTestUser(String username, String email) {
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER", "Standard User")));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName("Milestone 3 Test " + username);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setRoles(Set.of(userRole));
        user.setEnabled(true);
        user = userRepository.save(user);

        String token = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), Set.of("ROLE_USER"));
        return new TestUserAuth(user, token);
    }

    // =========================================================================
    // 1. Fetching all topics
    // =========================================================================
    @Test
    @DisplayName("1. Fetch all 28 roadmap topics in exact order")
    void test01_fetchAllTopics() throws Exception {
        mockMvc.perform(get("/api/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(28)))
                .andExpect(jsonPath("$.data[0].stepOrder", is(1)))
                .andExpect(jsonPath("$.data[0].name", is("Arrays")))
                .andExpect(jsonPath("$.data[0].questionCount", greaterThan(0)))
                .andExpect(jsonPath("$.data[27].stepOrder", is(28)))
                .andExpect(jsonPath("$.data[27].name", is("Advanced Topics")));
    }

    // =========================================================================
    // 2. Fetching all questions with pagination
    // =========================================================================
    @Test
    @DisplayName("2. Fetch all questions with pagination (403 total questions)")
    void test02_fetchAllQuestions() throws Exception {
        mockMvc.perform(get("/api/questions?page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalElements", is(403)))
                .andExpect(jsonPath("$.data.content", hasSize(20)))
                .andExpect(jsonPath("$.data.totalPages", is(21)));
    }

    // =========================================================================
    // 3. Fetching an individual question
    // =========================================================================
    @Test
    @DisplayName("3. Fetch individual question by ID with metadata")
    void test03_fetchIndividualQuestion() throws Exception {
        mockMvc.perform(get("/api/questions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", is(1)))
                .andExpect(jsonPath("$.data.problem", is("Move Zeroes")))
                .andExpect(jsonPath("$.data.topic", is("Arrays")))
                .andExpect(jsonPath("$.data.section", is("Basics & Traversal")))
                .andExpect(jsonPath("$.data.difficulty", is("Easy")))
                .andExpect(jsonPath("$.data.link", containsString("move-zeroes")))
                .andExpect(jsonPath("$.data.keyIdea", not(emptyOrNullString())));
    }

    // =========================================================================
    // 4. Filtering questions by topic
    // =========================================================================
    @Test
    @DisplayName("4. Filter questions by topic")
    void test04_filterQuestionsByTopic() throws Exception {
        mockMvc.perform(get("/api/questions/topic/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data[0].topic", is("Arrays")))
                .andExpect(jsonPath("$.data[0].topicId", is(1)));

        // Also test query parameter filter
        mockMvc.perform(get("/api/questions?topicId=1&size=50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].topicId", is(1)));
    }

    // =========================================================================
    // 5. Filtering questions by difficulty
    // =========================================================================
    @Test
    @DisplayName("5. Filter questions by difficulty (Hard = 56 questions)")
    void test05_filterQuestionsByDifficulty() throws Exception {
        mockMvc.perform(get("/api/questions/difficulty/Hard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(56)))
                .andExpect(jsonPath("$.data[0].difficulty", is("Hard")));
    }

    // =========================================================================
    // 6. Searching questions by name
    // =========================================================================
    @Test
    @DisplayName("6. Search questions by name")
    void test06_searchQuestionsByName() throws Exception {
        mockMvc.perform(get("/api/questions?search=Zeroes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.content[0].problem", containsString("Zeroes")));
    }

    // =========================================================================
    // 7. Pagination and sorting
    // =========================================================================
    @Test
    @DisplayName("7. Pagination and sorting: page=0, size=5, sort=id,desc")
    void test07_paginationAndSorting() throws Exception {
        mockMvc.perform(get("/api/questions?page=0&size=5&sort=id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content", hasSize(5)))
                .andExpect(jsonPath("$.data.content[0].id", is(403)))
                .andExpect(jsonPath("$.data.content[1].id", is(402)))
                .andExpect(jsonPath("$.data.content[4].id", is(399)));
    }

    // =========================================================================
    // 8. Creating user progress
    // =========================================================================
    @Test
    @DisplayName("8. Creating user progress: default on GET, persists on PUT")
    void test08_createUserProgress() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user8", "m3_test8@example.com");

        // Before creation, GET returns default NOT_STARTED
        mockMvc.perform(get("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.questionId", is(1)))
                .andExpect(jsonPath("$.data.status", is("NOT_STARTED")))
                .andExpect(jsonPath("$.data.attempts", is(0)));

        // Create progress via PUT
        UpdateQuestionProgressRequest updateReq = new UpdateQuestionProgressRequest(
                ProgressStatus.IN_PROGRESS,
                "Initial attempt",
                1,
                120,
                false,
                false
        );

        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.questionId", is(1)))
                .andExpect(jsonPath("$.data.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.data.attempts", is(1)))
                .andExpect(jsonPath("$.data.timeSpentSeconds", is(120)))
                .andExpect(jsonPath("$.data.notes", is("Initial attempt")));

        // Verify record in database
        assertThat(progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 1)).isPresent();
    }

    // =========================================================================
    // 9. Updating question status
    // =========================================================================
    @Test
    @DisplayName("9. Updating question status: sets date_solved on DONE, clears on undo")
    void test09_updateQuestionStatus() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user9", "m3_test9@example.com");

        // Update status to DONE
        UpdateQuestionStatusRequest doneReq = new UpdateQuestionStatusRequest(ProgressStatus.DONE);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doneReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.status", is("DONE")))
                .andExpect(jsonPath("$.data.dateSolved", is(LocalDate.now().toString())));

        // Update status back to IN_PROGRESS -> dateSolved cleared
        UpdateQuestionStatusRequest inProgReq = new UpdateQuestionStatusRequest(ProgressStatus.IN_PROGRESS);
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inProgReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.data.dateSolved").doesNotExist());
    }

    // =========================================================================
    // 10. Saving notes
    // =========================================================================
    @Test
    @DisplayName("10. Saving notes: preserves existing fields")
    void test10_saveNotes() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user10", "m3_test10@example.com");

        // Set status and attempts first
        UpdateQuestionProgressRequest initial = new UpdateQuestionProgressRequest(
                ProgressStatus.IN_PROGRESS,
                "Old notes",
                3,
                300,
                false,
                false
        );
        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initial)))
                .andExpect(status().isOk());

        // Update notes only
        UpdateNotesRequest notesReq = new UpdateNotesRequest("Optimal solution using two pointers");
        mockMvc.perform(patch("/api/progress/1/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(notesReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.notes", is("Optimal solution using two pointers")))
                .andExpect(jsonPath("$.data.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.data.attempts", is(3)))
                .andExpect(jsonPath("$.data.timeSpentSeconds", is(300)));
    }

    // =========================================================================
    // 11. Marking questions for revision
    // =========================================================================
    @Test
    @DisplayName("11. Marking questions for revision: toggles and explicit set")
    void test11_markQuestionForRevision() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user11", "m3_test11@example.com");

        // Toggle to true
        mockMvc.perform(patch("/api/progress/1/revision")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.markedForRevision", is(true)));

        // Toggle back to false
        mockMvc.perform(patch("/api/progress/1/revision")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.markedForRevision", is(false)));

        // Explicit set
        mockMvc.perform(patch("/api/progress/1/revision")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ToggleFlagRequest(true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.markedForRevision", is(true)));
    }

    // =========================================================================
    // 12. Marking questions for reattempt
    // =========================================================================
    @Test
    @DisplayName("12. Marking questions for reattempt: toggles and explicit set")
    void test12_markQuestionForReattempt() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user12", "m3_test12@example.com");

        // Toggle to true
        mockMvc.perform(patch("/api/progress/1/reattempt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.markedForReattempt", is(true)));

        // Toggle back to false
        mockMvc.perform(patch("/api/progress/1/reattempt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.markedForReattempt", is(false)));
    }

    // =========================================================================
    // 13. Updating attempts and time spent
    // =========================================================================
    @Test
    @DisplayName("13. Updating attempts and time spent")
    void test13_updateAttemptsAndTimeSpent() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user13", "m3_test13@example.com");

        UpdateQuestionProgressRequest req = new UpdateQuestionProgressRequest(
                ProgressStatus.IN_PROGRESS,
                "Debugging edge case",
                5,
                750,
                true,
                false
        );

        mockMvc.perform(put("/api/progress/2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attempts", is(5)))
                .andExpect(jsonPath("$.data.timeSpentSeconds", is(750)));

        UserQuestionProgress progress = progressRepository.findByUserIdAndQuestionId(auth.user().getId(), 2).orElseThrow();
        assertThat(progress.getAttempts()).isEqualTo(5);
        assertThat(progress.getTimeSpentSeconds()).isEqualTo(750);
    }

    // =========================================================================
    // 14. Rejecting invalid question IDs
    // =========================================================================
    @Test
    @DisplayName("14. Rejecting invalid question IDs: HTTP 404 Not Found")
    void test14_rejectInvalidQuestionIds() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user14", "m3_test14@example.com");

        // GET non-existent question progress
        mockMvc.perform(get("/api/progress/9999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", is("Not Found")));

        // PUT non-existent question progress
        UpdateQuestionProgressRequest req = new UpdateQuestionProgressRequest(
                ProgressStatus.DONE, null, 1, 60, false, false
        );
        mockMvc.perform(put("/api/progress/9999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());

        // GET non-existent catalog question
        mockMvc.perform(get("/api/questions/9999"))
                .andExpect(status().isNotFound());
    }

    // =========================================================================
    // 15. Rejecting negative values
    // =========================================================================
    @Test
    @DisplayName("15. Rejecting negative attempts and time values: HTTP 400 Bad Request")
    void test15_rejectNegativeValues() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user15", "m3_test15@example.com");

        // Negative attempts
        UpdateQuestionProgressRequest negAttempts = new UpdateQuestionProgressRequest(
                ProgressStatus.IN_PROGRESS, null, -1, 60, false, false
        );
        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negAttempts)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Validation Failed")));

        // Negative time
        UpdateQuestionProgressRequest negTime = new UpdateQuestionProgressRequest(
                ProgressStatus.IN_PROGRESS, null, 1, -100, false, false
        );
        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negTime)))
                .andExpect(status().isBadRequest());
    }

    // =========================================================================
    // 16. Preventing duplicate progress records
    // =========================================================================
    @Test
    @DisplayName("16. Preventing duplicate progress records: UNIQUE constraint respected")
    void test16_preventDuplicateProgressRecords() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user16", "m3_test16@example.com");

        for (int i = 1; i <= 3; i++) {
            UpdateQuestionProgressRequest req = new UpdateQuestionProgressRequest(
                    ProgressStatus.IN_PROGRESS, "Attempt " + i, i, i * 60, false, false
            );
            mockMvc.perform(put("/api/progress/1")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk());
        }

        List<UserQuestionProgress> records = progressRepository.findByUserId(auth.user().getId());
        assertThat(records).hasSize(1);
        assertThat(records.get(0).getAttempts()).isEqualTo(3);
    }

    // =========================================================================
    // 17. User A cannot read User B's progress
    // =========================================================================
    @Test
    @DisplayName("17. Cross-User Security: User A cannot read User B's progress")
    void test17_userACannotReadUserBProgress() throws Exception {
        TestUserAuth userA = createTestUser("m3_test_user17a", "m3_test17a@example.com");
        TestUserAuth userB = createTestUser("m3_test_user17b", "m3_test17b@example.com");

        // User A marks Question 1 DONE with private notes
        UpdateQuestionProgressRequest reqA = new UpdateQuestionProgressRequest(
                ProgressStatus.DONE, "User A confidential notes", 2, 300, true, false
        );
        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqA)))
                .andExpect(status().isOk());

        // User B reads Question 1 progress -> sees default NOT_STARTED with no notes
        mockMvc.perform(get("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questionId", is(1)))
                .andExpect(jsonPath("$.data.status", is("NOT_STARTED")))
                .andExpect(jsonPath("$.data.notes").doesNotExist())
                .andExpect(jsonPath("$.data.attempts", is(0)));

        // User B fetches all progress -> empty list
        mockMvc.perform(get("/api/progress")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    // =========================================================================
    // 18. User A cannot modify User B's progress
    // =========================================================================
    @Test
    @DisplayName("18. Cross-User Security: User B cannot modify User A's progress")
    void test18_userACannotModifyUserBProgress() throws Exception {
        TestUserAuth userA = createTestUser("m3_test_user18a", "m3_test18a@example.com");
        TestUserAuth userB = createTestUser("m3_test_user18b", "m3_test18b@example.com");

        // User A marks Q1 as DONE with notes
        UpdateQuestionProgressRequest reqA = new UpdateQuestionProgressRequest(
                ProgressStatus.DONE, "User A original notes", 5, 600, true, false
        );
        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqA)))
                .andExpect(status().isOk());

        // User B sends an update for Q1 as IN_PROGRESS with User B notes
        UpdateQuestionProgressRequest reqB = new UpdateQuestionProgressRequest(
                ProgressStatus.IN_PROGRESS, "User B modified notes", 1, 50, false, false
        );
        mockMvc.perform(put("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqB)))
                .andExpect(status().isOk());

        // Verify User A's progress is UNTOUCHED
        mockMvc.perform(get("/api/progress/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("DONE")))
                .andExpect(jsonPath("$.data.notes", is("User A original notes")))
                .andExpect(jsonPath("$.data.attempts", is(5)))
                .andExpect(jsonPath("$.data.markedForRevision", is(true)));
    }

    // =========================================================================
    // 19. Correct progress summary calculations
    // =========================================================================
    @Test
    @DisplayName("19. Progress Summary: Accurate calculation across database records")
    void test19_correctProgressSummaryCalculations() throws Exception {
        TestUserAuth auth = createTestUser("m3_test_user19", "m3_test19@example.com");

        // Initially: 0 completed, 0 in-progress, 403 not-started
        mockMvc.perform(get("/api/progress/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalQuestions", is(403)))
                .andExpect(jsonPath("$.data.completedQuestions", is(0)))
                .andExpect(jsonPath("$.data.inProgressQuestions", is(0)))
                .andExpect(jsonPath("$.data.notStartedQuestions", is(403)))
                .andExpect(jsonPath("$.data.completionPercentage", is(0.0)));

        // Solve 1 Easy (Q1), 1 Medium (Q7), 1 Hard (Q180)
        mockMvc.perform(patch("/api/progress/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateQuestionStatusRequest(ProgressStatus.DONE))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/progress/7/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateQuestionStatusRequest(ProgressStatus.DONE))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/progress/180/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateQuestionStatusRequest(ProgressStatus.DONE))))
                .andExpect(status().isOk());

        // 1 In Progress (Q2)
        mockMvc.perform(patch("/api/progress/2/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateQuestionStatusRequest(ProgressStatus.IN_PROGRESS))))
                .andExpect(status().isOk());

        // 2 Marked for revision (Q1, Q2)
        mockMvc.perform(patch("/api/progress/1/revision")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ToggleFlagRequest(true))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/progress/2/revision")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ToggleFlagRequest(true))))
                .andExpect(status().isOk());

        // 1 Marked for reattempt (Q7)
        mockMvc.perform(patch("/api/progress/7/reattempt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ToggleFlagRequest(true))))
                .andExpect(status().isOk());

        // Verify summary
        mockMvc.perform(get("/api/progress/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalQuestions", is(403)))
                .andExpect(jsonPath("$.data.completedQuestions", is(3)))
                .andExpect(jsonPath("$.data.inProgressQuestions", is(1)))
                .andExpect(jsonPath("$.data.notStartedQuestions", is(399)))
                .andExpect(jsonPath("$.data.easyCompleted", is(1)))
                .andExpect(jsonPath("$.data.mediumCompleted", is(1)))
                .andExpect(jsonPath("$.data.hardCompleted", is(1)))
                .andExpect(jsonPath("$.data.revisionCount", is(2)))
                .andExpect(jsonPath("$.data.reattemptCount", is(1)))
                .andExpect(jsonPath("$.data.completionPercentage", is(0.7)));
    }

    // =========================================================================
    // 20. Rejecting unauthenticated requests
    // =========================================================================
    @Test
    @DisplayName("20. Reject unauthenticated requests to protected endpoints: HTTP 401")
    void test20_rejectUnauthenticatedRequests() throws Exception {
        // GET /api/progress
        mockMvc.perform(get("/api/progress"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("Unauthorized")));

        // GET /api/progress/1
        mockMvc.perform(get("/api/progress/1"))
                .andExpect(status().isUnauthorized());

        // PUT /api/progress/1
        mockMvc.perform(put("/api/progress/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        // PATCH /api/progress/1/status
        mockMvc.perform(patch("/api/progress/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isUnauthorized());

        // GET /api/progress/summary
        mockMvc.perform(get("/api/progress/summary"))
                .andExpect(status().isUnauthorized());
    }
}
