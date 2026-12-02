package com.questdsa.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.AcceptReplanRequest;
import com.questdsa.dto.CreateRoadmapRequest;
import com.questdsa.dto.LoginRequest;
import com.questdsa.dto.RegisterRequest;
import com.questdsa.entity.Question;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.RoadmapRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.service.RoadmapScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
public class HybridRoadmapIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private RoadmapRepository roadmapRepository;

    @Autowired
    private RoadmapScheduler scheduler;

    private String userToken;
    private String otherUserToken;

    @BeforeEach
    void setUp() throws Exception {
        userToken = registerAndGetToken("roadmap_user_" + UUID.randomUUID().toString().substring(0, 8));
        otherUserToken = registerAndGetToken("other_user_" + UUID.randomUUID().toString().substring(0, 8));
    }

    private String registerAndGetToken(String username) throws Exception {
        String email = username + "@example.com";
        String password = "Password123!";

        RegisterRequest registerReq = new RegisterRequest();
        registerReq.setName(username);
        registerReq.setUsername(username);
        registerReq.setEmail(email);
        registerReq.setPassword(password);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        LoginRequest loginReq = new LoginRequest();
        loginReq.setUsernameOrEmail(username);
        loginReq.setPassword(password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        return objectMapper.readTree(responseBody).path("data").path("accessToken").asText();
    }

    @Test
    @DisplayName("Test 1: RoadmapScheduler distributes 403 questions deterministically across 15, 30, 45, 60, 90 days")
    void test01_schedulerDistribution() {
        List<Question> allQuestions = questionRepository.findAllByOrderByIdAsc();
        assertThat(allQuestions).hasSize(403);

        int[] testDurations = {15, 30, 45, 60, 90};
        for (int duration : testDurations) {
            List<RoadmapScheduler.ScheduledDay> schedule = scheduler.generateSchedule(allQuestions, duration, LocalDate.now());
            assertThat(schedule).hasSize(duration);

            int totalAssigned = schedule.stream().mapToInt(sd -> sd.questions().size()).sum();
            assertThat(totalAssigned).isEqualTo(403);

            int minDaily = schedule.stream().mapToInt(sd -> sd.questions().size()).min().orElse(0);
            int maxDaily = schedule.stream().mapToInt(sd -> sd.questions().size()).max().orElse(0);
            assertThat(maxDaily - minDaily).isLessThanOrEqualTo(1); // Smoothly balanced workload
        }
    }

    @Test
    @DisplayName("Test 2: Preview schedule generation returns accurate metrics and topic distributions")
    void test02_previewSchedule() throws Exception {
        CreateRoadmapRequest req = new CreateRoadmapRequest();
        req.setDurationDays(45);
        req.setStartDate(LocalDate.now());

        mockMvc.perform(post("/api/roadmap/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.durationDays").value(45))
                .andExpect(jsonPath("$.data.totalQuestions").value(403))
                .andExpect(jsonPath("$.data.dailyAverage").isNumber())
                .andExpect(jsonPath("$.data.topicDistribution").isMap())
                .andExpect(jsonPath("$.data.difficultyDistribution").isMap());
    }

    @Test
    @DisplayName("Test 3: Create Hybrid Roadmap with 30 days and verify snapshot membership")
    void test03_createRoadmapAndVerifySnapshot() throws Exception {
        CreateRoadmapRequest req = new CreateRoadmapRequest();
        req.setName("Full 30-Day Hardcore Prep");
        req.setDurationDays(30);
        req.setStartDate(LocalDate.now());

        MvcResult result = mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.durationDays").value(30))
                .andExpect(jsonPath("$.data.totalQuestions").value(403))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.scheduleVersion").value(1))
                .andReturn();

        long roadmapId = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Verify days list
        mockMvc.perform(get("/api/roadmap/" + roadmapId + "/days")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(30)))
                .andExpect(jsonPath("$.data[0].dayNumber").value(1))
                .andExpect(jsonPath("$.data[0].tasks", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data[29].dayNumber").value(30));
    }

    @Test
    @DisplayName("Test 4: Get today's roadmap tasks and verify active status")
    void test04_getTodayRoadmapTasks() throws Exception {
        CreateRoadmapRequest req = new CreateRoadmapRequest();
        req.setDurationDays(60);
        req.setStartDate(LocalDate.now());

        mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/roadmap/today")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("active"))
                .andExpect(jsonPath("$.data.tasks", hasSize(greaterThan(0))));
    }

    @Test
    @DisplayName("Test 5: Adaptive replanning proposal and acceptance increases schedule version")
    void test05_replanProposalAndAcceptance() throws Exception {
        CreateRoadmapRequest req = new CreateRoadmapRequest();
        req.setDurationDays(15);
        req.setStartDate(LocalDate.now().minusDays(5)); // Simulate elapsed time

        MvcResult createRes = mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        long roadmapId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Get proposal
        mockMvc.perform(get("/api/roadmap/" + roadmapId + "/replan-proposal")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.statusAssessment").isNotEmpty())
                .andExpect(jsonPath("$.data.proposalMessage").isNotEmpty());

        // Accept replan: extend duration by 10 days
        AcceptReplanRequest acceptReq = new AcceptReplanRequest();
        acceptReq.setReason("Behind schedule due to semester exams, extending roadmap");
        acceptReq.setExtendDays(10);
        acceptReq.setRevisedDailyTarget(5);

        mockMvc.perform(post("/api/roadmap/" + roadmapId + "/replan-accept")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scheduleVersion").value(2))
                .andExpect(jsonPath("$.data.durationDays").value(25));
    }

    @Test
    @DisplayName("Test 6: Multi-user isolation prevents unauthorized cross-account roadmap access")
    void test06_multiUserIsolation() throws Exception {
        CreateRoadmapRequest req = new CreateRoadmapRequest();
        req.setDurationDays(30);

        MvcResult createRes = mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        long roadmapId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Attempt to access userToken's roadmap using otherUserToken -> 404 Not Found
        mockMvc.perform(get("/api/roadmap/" + roadmapId + "/days")
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Test 7: Pattern library endpoints return all 29 patterns with clues and complexity")
    void test07_patternLibraryEndpoints() throws Exception {
        mockMvc.perform(get("/api/patterns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(29)))
                .andExpect(jsonPath("$.data[0].pattern").isNotEmpty())
                .andExpect(jsonPath("$.data[0].recognitionClues").isNotEmpty())
                .andExpect(jsonPath("$.data[0].coreIdea").isNotEmpty())
                .andExpect(jsonPath("$.data[0].typicalComplexity").isNotEmpty());
    }

    @Test
    @DisplayName("Test 8: Strict mathematical scheduling invariants across 15, 30, 45, 60, 90 and custom durations")
    void test08_schedulingInvariantsAndTopicProgression() {
        List<Question> allQuestions = questionRepository.findAllByOrderByIdAsc();
        assertThat(allQuestions).hasSize(403);
        Set<Integer> allExpectedIds = allQuestions.stream().map(Question::getId).collect(java.util.stream.Collectors.toSet());

        int[] durationsToTest = {15, 20, 25, 30, 45, 60, 75, 90, 120};

        for (int duration : durationsToTest) {
            List<RoadmapScheduler.ScheduledDay> schedule = scheduler.generateSchedule(allQuestions, duration, LocalDate.now());
            assertThat(schedule).hasSize(duration);

            Set<Integer> seenIds = new java.util.HashSet<>();
            int totalQuestionsAssigned = 0;
            Integer lastTopicStep = null;

            for (RoadmapScheduler.ScheduledDay sd : schedule) {
                totalQuestionsAssigned += sd.questions().size();
                for (Question q : sd.questions()) {
                    // Check no duplicates
                    boolean isNew = seenIds.add(q.getId());
                    assertThat(isNew).as("Duplicate question found: ID " + q.getId() + " in duration " + duration).isTrue();

                    // Check topic ordering (topics should be monotonically non-decreasing in curriculum stepOrder)
                    int currentStep = q.getTopic() != null ? q.getTopic().getStepOrder() : 999;
                    if (lastTopicStep != null) {
                        assertThat(currentStep).as("Topic step out of order in duration " + duration).isGreaterThanOrEqualTo(lastTopicStep);
                    }
                    lastTopicStep = currentStep;
                }
            }

            // Invariant 1: Sum of daily assignments equals catalog count (403)
            assertThat(totalQuestionsAssigned).as("Total questions in duration " + duration).isEqualTo(403);

            // Invariant 2: No question is omitted
            assertThat(seenIds).as("All 403 questions scheduled in duration " + duration).isEqualTo(allExpectedIds);

            // Invariant 3: Daily distribution smoothness
            int minDaily = schedule.stream().mapToInt(sd -> sd.questions().size()).min().orElse(0);
            int maxDaily = schedule.stream().mapToInt(sd -> sd.questions().size()).max().orElse(0);
            assertThat(maxDaily - minDaily).as("Workload balance deviation in duration " + duration).isLessThanOrEqualTo(1);
        }
    }

    @Test
    @DisplayName("Test 9: Switching roadmap duration preserves completed questions, XP, and progress")
    void test09_switchingDurationPreservesProgress() throws Exception {
        // Step 1: Solve Question #1 via progress API
        mockMvc.perform(patch("/api/progress/1/status")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isOk());

        // Step 2: Create 30-day roadmap
        CreateRoadmapRequest req30 = new CreateRoadmapRequest();
        req30.setName("30-Day Plan");
        req30.setDurationDays(30);
        req30.setStartDate(LocalDate.now());

        MvcResult res30 = mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req30)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedQuestions").value(1))
                .andReturn();

        long id30 = objectMapper.readTree(res30.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Verify task for question #1 in 30-day roadmap is COMPLETED
        mockMvc.perform(get("/api/roadmap/" + id30 + "/days")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].tasks[0].completed").value(true));

        // Step 3: Switch to 15-day roadmap
        CreateRoadmapRequest req15 = new CreateRoadmapRequest();
        req15.setName("15-Day Sprint");
        req15.setDurationDays(15);
        req15.setStartDate(LocalDate.now());

        MvcResult res15 = mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req15)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedQuestions").value(1))
                .andExpect(jsonPath("$.data.durationDays").value(15))
                .andReturn();

        long id15 = objectMapper.readTree(res15.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Verify question #1 remains COMPLETED in 15-day roadmap
        mockMvc.perform(get("/api/roadmap/" + id15 + "/days")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].tasks[0].completed").value(true));

        // Step 4: Switch to custom 45-day roadmap
        CreateRoadmapRequest req45 = new CreateRoadmapRequest();
        req45.setName("Custom 45-Day Path");
        req45.setDurationDays(45);
        req45.setStartDate(LocalDate.now());

        MvcResult res45 = mockMvc.perform(post("/api/roadmap")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req45)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedQuestions").value(1))
                .andExpect(jsonPath("$.data.durationDays").value(45))
                .andReturn();

        long id45 = objectMapper.readTree(res45.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Verify question #1 remains COMPLETED in 45-day roadmap
        mockMvc.perform(get("/api/roadmap/" + id45 + "/days")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].tasks[0].completed").value(true));
    }
}
