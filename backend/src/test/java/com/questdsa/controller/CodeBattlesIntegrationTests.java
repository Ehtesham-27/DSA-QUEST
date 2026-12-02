package com.questdsa.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.LoginRequest;
import com.questdsa.dto.RegisterRequest;
import com.questdsa.dto.battle.BattleCreateRequest;
import com.questdsa.dto.battle.BattleSubmitRequest;
import com.questdsa.dto.battle.MatchmakingRequest;
import com.questdsa.entity.battle.BattleDifficulty;
import com.questdsa.entity.battle.BattleStatus;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.battle.BattleProblemRepository;
import com.questdsa.repository.battle.BattleRepository;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
public class CodeBattlesIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BattleRepository battleRepository;

    @Autowired
    private BattleProblemRepository problemRepository;

    private String userAToken;
    private String userAUsername;
    private String userBToken;
    private String userBUsername;
    private String userCToken;

    @BeforeEach
    void setUp() throws Exception {
        userAUsername = "warrior_a_" + UUID.randomUUID().toString().substring(0, 8);
        userAToken = registerAndGetToken(userAUsername);

        userBUsername = "warrior_b_" + UUID.randomUUID().toString().substring(0, 8);
        userBToken = registerAndGetToken(userBUsername);

        userCToken = registerAndGetToken("warrior_c_" + UUID.randomUUID().toString().substring(0, 8));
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

        String responseStr = result.getResponse().getContentAsString();
        return objectMapper.readTree(responseStr).path("data").path("accessToken").asText();
    }

    @Test
    @DisplayName("Test 1: Available Battle Problems Catalog is seeded and accessible")
    void test01_availableProblemsAreSeededAndAccessible() throws Exception {
        mockMvc.perform(get("/api/battles/problems")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$.data[0].slug", notNullValue()))
                .andExpect(jsonPath("$.data[0].title", notNullValue()))
                .andExpect(jsonPath("$.data[0].difficulty", notNullValue()))
                .andExpect(jsonPath("$.data[0].topic", notNullValue()));
    }

    @Test
    @DisplayName("Test 2: Friend Invitation Lifecycle (Send -> Incoming -> Accept -> Ready)")
    void test02_friendInvitationLifecycle() throws Exception {
        // User A sends invitation to User B
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                900,
                null
        );

        MvcResult inviteResult = mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.status", is("WAITING_FOR_OPPONENT")))
                .andReturn();

        long battleId = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // User B checks incoming invitations
        MvcResult incResult = mockMvc.perform(get("/api/battles/invitations/incoming")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].inviterUsername", is(userAUsername)))
                .andReturn();

        long invitationId = objectMapper.readTree(incResult.getResponse().getContentAsString())
                .get("data").get(0).get("id").asLong();

        // User B accepts invitation
        mockMvc.perform(post("/api/battles/invitations/" + invitationId + "/accept")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("READY")));

        // Check battle status is now READY
        mockMvc.perform(get("/api/battles/" + battleId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("READY")))
                .andExpect(jsonPath("$.data.participants", hasSize(2)));
    }

    @Test
    @DisplayName("Test 3: Battle Access Isolation (Third-Party User cannot view private battle)")
    void test03_battleAccessIsolation() throws Exception {
        // User A creates private battle with User B
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                900,
                null
        );

        MvcResult inviteResult = mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andReturn();

        long battleId = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // User C (uninvited third party) attempts to fetch private battle -> Forbidden/Error
        mockMvc.perform(get("/api/battles/" + battleId)
                        .header("Authorization", "Bearer " + userCToken))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Test 4: Ready and Battle Start Transitions")
    void test04_readyAndBattleStartTransitions() throws Exception {
        // User A invites User B
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                900,
                null
        );

        MvcResult inviteResult = mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andReturn();

        long battleId = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // User B accepts
        MvcResult incResult = mockMvc.perform(get("/api/battles/invitations/incoming")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andReturn();

        long invitationId = objectMapper.readTree(incResult.getResponse().getContentAsString())
                .get("data").get(0).get("id").asLong();

        mockMvc.perform(post("/api/battles/invitations/" + invitationId + "/accept")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk());

        // User A marks READY
        mockMvc.perform(post("/api/battles/" + battleId + "/ready")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("READY")));

        // User B marks READY -> Battle starts immediately!
        mockMvc.perform(post("/api/battles/" + battleId + "/ready")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.data.startTime", notNullValue()))
                .andExpect(jsonPath("$.data.endTime", notNullValue()))
                .andExpect(jsonPath("$.data.remainingSeconds", greaterThan(0)));
    }

    @Test
    @DisplayName("Test 5: Code Submission, Balanced Judging and Rewards Integration")
    void test05_codeSubmissionAndBalancedJudging() throws Exception {
        // Setup and start battle with Two Sum problem
        Long twoSumId = problemRepository.findBySlug("two-sum").map(com.questdsa.entity.battle.BattleProblem::getId).orElse(null);
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                900,
                twoSumId
        );

        MvcResult inviteResult = mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andReturn();

        long battleId = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        MvcResult incResult = mockMvc.perform(get("/api/battles/invitations/incoming")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andReturn();

        long invitationId = objectMapper.readTree(incResult.getResponse().getContentAsString())
                .get("data").get(0).get("id").asLong();

        mockMvc.perform(post("/api/battles/invitations/" + invitationId + "/accept")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/battles/" + battleId + "/ready")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/battles/" + battleId + "/ready")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk());

        // User A submits starter code (fails test cases)
        BattleSubmitRequest submitReqA = new BattleSubmitRequest("python", "class Solution:\n    def twoSum(self, nums, target):\n        return []\n");
        mockMvc.perform(post("/api/battles/" + battleId + "/submissions")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReqA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verdict", is("WRONG_ANSWER")));

        // User B submits working solution (passes test cases)
        String workingSolution = """
                class Solution:
                    def twoSum(self, nums, target):
                        seen = {}
                        for i, num in enumerate(nums):
                            diff = target - num
                            if diff in seen:
                                return [seen[diff], i]
                            seen[num] = i
                        return []
                """;
        BattleSubmitRequest submitReqB = new BattleSubmitRequest("python", workingSolution);
        mockMvc.perform(post("/api/battles/" + battleId + "/submissions")
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReqB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verdict", is("ACCEPTED")))
                .andExpect(jsonPath("$.data.passedTestCases", greaterThan(0)));

        // User A forfeits -> concludes battle
        mockMvc.perform(post("/api/battles/" + battleId + "/forfeit")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("COMPLETED")))
                .andExpect(jsonPath("$.data.winner.username", is(userBUsername)));
    }

    @Test
    @DisplayName("Test 6: Public Matchmaking Queue and Automatic Pairing")
    void test06_publicMatchmakingQueueAndPairing() throws Exception {
        MatchmakingRequest req = new MatchmakingRequest("python", BattleDifficulty.EASY, 900);

        // User A joins queue -> queued
        mockMvc.perform(post("/api/battles/matchmaking/join")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.queued", is(true)))
                .andExpect(jsonPath("$.data.matched", is(false)));

        // User B joins queue with same params -> matched immediately!
        mockMvc.perform(post("/api/battles/matchmaking/join")
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matched", is(true)))
                .andExpect(jsonPath("$.data.battleId", notNullValue()));
    }

    @Test
    @DisplayName("Test 7: Competitive Leaderboard & Stats Endpoints")
    void test07_leaderboardAndStatsEndpoints() throws Exception {
        // Fetch current user stats
        mockMvc.perform(get("/api/battles/stats/me")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rating", greaterThanOrEqualTo(100)))
                .andExpect(jsonPath("$.data.username", is(userAUsername)));

        // Fetch leaderboard
        mockMvc.perform(get("/api/battles/leaderboard")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", notNullValue()));
    }

    @Test
    @DisplayName("Test 8: Hidden Test Cases Confidentiality (Never Exposed to Frontend)")
    void test08_hiddenTestCasesConfidentiality() throws Exception {
        // Create a battle
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                900,
                null
        );

        MvcResult result = mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        // Ensure "Large integers" or hidden test data is not in publicTestCases
        assertThat(json).doesNotContain("Large integers");
        assertThat(json).doesNotContain("1000000000");
    }

    @Test
    @DisplayName("Test 9: Duplicate Pending Invitation Rejection")
    void test09_duplicateInvitationRejection() throws Exception {
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                900,
                null
        );

        // First invitation -> 200 OK
        mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk());

        // Duplicate second invitation to same user -> 400 Bad Request
        mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("already have an active pending invitation")));
    }

    @Test
    @DisplayName("Test 10: Submission After Deadline Rejection")
    void test10_submissionAfterDeadlineRejection() throws Exception {
        // Create battle with duration = 1 second
        BattleCreateRequest createReq = new BattleCreateRequest(
                userBUsername,
                BattleDifficulty.EASY,
                "python",
                1,
                null
        );

        MvcResult createResult = mockMvc.perform(post("/api/battles/invitations")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andReturn();

        Long battleId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // User B accepts via incoming invitations API
        MvcResult incResult = mockMvc.perform(get("/api/battles/invitations/incoming")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andReturn();

        long invId = objectMapper.readTree(incResult.getResponse().getContentAsString())
                .get("data").get(0).get("id").asLong();

        mockMvc.perform(post("/api/battles/invitations/" + invId + "/accept")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk());

        // Both ready up -> starts battle with 1s duration
        mockMvc.perform(post("/api/battles/" + battleId + "/ready")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/battles/" + battleId + "/ready")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk());

        // Wait past 1s duration + 5s latency grace period
        com.questdsa.entity.battle.Battle battle = battleRepository.findById(battleId).orElseThrow();
        battle.setEndTime(java.time.Instant.now().minusSeconds(10));
        battleRepository.save(battle);

        // Attempt late submission -> 400 Bad Request
        BattleSubmitRequest submitReq = new BattleSubmitRequest("python", "class Solution:\n    pass\n");
        mockMvc.perform(post("/api/battles/" + battleId + "/submissions")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("time limit has expired")));
    }
}
