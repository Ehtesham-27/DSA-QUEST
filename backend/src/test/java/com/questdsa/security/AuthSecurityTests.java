package com.questdsa.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.LoginRequest;
import com.questdsa.dto.RegisterRequest;
import com.questdsa.entity.RefreshToken;
import com.questdsa.entity.Role;
import com.questdsa.entity.User;
import com.questdsa.entity.UserSettings;
import com.questdsa.repository.RefreshTokenRepository;
import com.questdsa.repository.RoleRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.UserSettingsRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSettingsRepository userSettingsRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private TokenHashUtil tokenHashUtil;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanUpTestUsers() {
        if (loginRateLimiter != null) {
            loginRateLimiter.reset();
        }
        jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'auth_test_%' OR username LIKE 'auth_rate_%')");
        jdbcTemplate.update("DELETE FROM user_settings WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'auth_test_%' OR username LIKE 'auth_rate_%')");
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'auth_test_%' OR username LIKE 'auth_rate_%')");
        jdbcTemplate.update("DELETE FROM users WHERE username LIKE 'auth_test_%' OR username LIKE 'auth_rate_%'");
    }

    // =========================================================================
    // 1. Successful Registration
    // =========================================================================
    @Test
    @DisplayName("1. Successful Registration: POST /api/auth/register")
    void test1_successfulRegistration() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "Ada Lovelace",
                "auth_test_ada",
                "auth_test_ada@example.com",
                "P@ssword12345"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", containsString("registered successfully")))
                .andExpect(jsonPath("$.data.username", is("auth_test_ada")))
                .andExpect(jsonPath("$.data.email", is("auth_test_ada@example.com")))
                .andExpect(jsonPath("$.data.fullName", is("Ada Lovelace")))
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_USER")))
                .andExpect(jsonPath("$.data.settings.dailyGoal", is(6)))
                .andExpect(jsonPath("$.data.settings.soundEffects", is(true)))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        // Verify in database
        Optional<User> userOpt = userRepository.findByUsername("auth_test_ada");
        assertThat(userOpt).isPresent();
        User user = userOpt.get();
        assertThat(user.getFullName()).isEqualTo("Ada Lovelace");
        assertThat(user.getPasswordHash()).isNotEqualTo("P@ssword12345");
        assertThat(passwordEncoder.matches("P@ssword12345", user.getPasswordHash())).isTrue();

        // Verify associated UserSettings record created
        Optional<UserSettings> settingsOpt = userSettingsRepository.findById(user.getId());
        assertThat(settingsOpt).isPresent();
        assertThat(settingsOpt.get().getDailyGoal()).isEqualTo(6);
    }

    // =========================================================================
    // 2. Duplicate Username Rejection
    // =========================================================================
    @Test
    @DisplayName("2. Duplicate Username Rejection: HTTP 409 Conflict")
    void test2_duplicateUsernameRejection() throws Exception {
        RegisterRequest first = new RegisterRequest(
                "Original User",
                "auth_test_dup_user",
                "auth_test_orig@example.com",
                "Password123!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        RegisterRequest duplicate = new RegisterRequest(
                "Duplicate Username Attempt",
                "auth_test_dup_user",
                "auth_test_different@example.com",
                "Password123!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.error", is("Username Conflict")))
                .andExpect(jsonPath("$.message", containsString("already taken")));
    }

    // =========================================================================
    // 3. Duplicate Email Rejection
    // =========================================================================
    @Test
    @DisplayName("3. Duplicate Email Rejection: HTTP 409 Conflict")
    void test3_duplicateEmailRejection() throws Exception {
        RegisterRequest first = new RegisterRequest(
                "User One",
                "auth_test_email1",
                "auth_test_shared@example.com",
                "Password123!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        RegisterRequest duplicate = new RegisterRequest(
                "User Two",
                "auth_test_email2",
                "auth_test_shared@example.com",
                "Password123!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.error", is("Email Conflict")))
                .andExpect(jsonPath("$.message", containsString("already registered")));
    }

    // =========================================================================
    // 4. Password BCrypt Verification
    // =========================================================================
    @Test
    @DisplayName("4. Password BCrypt Verification: Work Factor 12 and Secure Hashing")
    void test4_passwordBCryptVerification() throws Exception {
        String rawPassword = "ComplexPassword#2026";
        RegisterRequest request = new RegisterRequest(
                "BCrypt Verification",
                "auth_test_bcrypt",
                "auth_test_bcrypt@example.com",
                rawPassword
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        User user = userRepository.findByUsername("auth_test_bcrypt").orElseThrow();
        String hash = user.getPasswordHash();

        // Must never store plaintext
        assertThat(hash).isNotEqualTo(rawPassword);

        // BCrypt with work factor 12 format: $2a$12$ or $2b$12$
        assertThat(hash).matches("^\\$2[ab]\\$12\\$[./A-Za-z0-9]{53}$");

        // Verify encoder matches
        assertThat(passwordEncoder.matches(rawPassword, hash)).isTrue();
        assertThat(passwordEncoder.matches("IncorrectPassword!", hash)).isFalse();
    }

    // =========================================================================
    // 5. Successful Login
    // =========================================================================
    @Test
    @DisplayName("5. Successful Login: Username/Email Login, JWT Access Token & HttpOnly Cookie")
    void test5_successfulLogin() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Grace Hopper",
                "auth_test_grace",
                "auth_test_grace@navy.mil",
                "CompilerQueen1!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // 5a. Login via Username
        LoginRequest usernameLogin = new LoginRequest("auth_test_grace", "CompilerQueen1!");
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(usernameLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.data.expiresInMs", is(900000)))
                .andExpect(jsonPath("$.data.user.username", is("auth_test_grace")))
                .andExpect(cookie().exists("questdsa_refresh_token"))
                .andExpect(cookie().httpOnly("questdsa_refresh_token", true))
                .andExpect(cookie().path("questdsa_refresh_token", "/api/auth"))
                .andReturn();

        // Verify refresh token cookie is opaque and raw token is NOT in JSON body
        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).doesNotContain("refreshToken");
        assertThat(responseBody).doesNotContain("tokenHash");

        Cookie refreshCookie = result.getResponse().getCookie("questdsa_refresh_token");
        assertThat(refreshCookie).isNotNull();
        String rawRefreshToken = refreshCookie.getValue();
        assertThat(rawRefreshToken).isNotBlank();

        // Verify only the SHA-256 hash is in MySQL database
        String tokenHash = tokenHashUtil.sha256Hex(rawRefreshToken);
        Optional<RefreshToken> storedTokenOpt = refreshTokenRepository.findByTokenHash(tokenHash);
        assertThat(storedTokenOpt).isPresent();
        assertThat(storedTokenOpt.get().isRevoked()).isFalse();

        // 5b. Login via Email (case-insensitive check)
        LoginRequest emailLogin = new LoginRequest("AUTH_TEST_GRACE@NAVY.MIL", "CompilerQueen1!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emailLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.user.email", is("auth_test_grace@navy.mil")));
    }

    // =========================================================================
    // 6. Invalid Password Rejection
    // =========================================================================
    @Test
    @DisplayName("6. Invalid Password Rejection: HTTP 401 Unauthorized")
    void test6_invalidPasswordRejection() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Alan Turing",
                "auth_test_alan",
                "auth_test_alan@bletchley.uk",
                "EnigmaBreaker2026!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // Incorrect password
        LoginRequest badPassword = new LoginRequest("auth_test_alan", "WrongPassword123!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badPassword)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("Invalid username/email or password")));

        // Non-existent user
        LoginRequest badUser = new LoginRequest("auth_test_nonexistent", "SomePassword123!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badUser)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("Invalid username/email or password")));
    }

    // =========================================================================
    // 7. JWT Validation
    // =========================================================================
    @Test
    @DisplayName("7. JWT Validation: Valid signature, claims parsing, and tamper rejection")
    void test7_jwtValidation() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Margaret Hamilton",
                "auth_test_margaret",
                "auth_test_margaret@mit.edu",
                "Apollo11Guidance!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        User user = userRepository.findByUsername("auth_test_margaret").orElseThrow();
        String validToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), Set.of("ROLE_USER"));

        // Verify valid token validation and claims
        assertThat(jwtTokenProvider.validateToken(validToken)).isTrue();
        assertThat(jwtTokenProvider.getUsernameFromToken(validToken)).isEqualTo("auth_test_margaret");
        assertThat(jwtTokenProvider.getUserIdFromToken(validToken)).isEqualTo(user.getId());
        assertThat(jwtTokenProvider.getRolesFromToken(validToken)).contains("ROLE_USER");

        // Verify tamper rejection
        String tamperedToken = validToken.substring(0, validToken.length() - 5) + "abcde";
        assertThat(jwtTokenProvider.validateToken(tamperedToken)).isFalse();

        // Verify access to protected endpoint with valid JWT
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.username", is("auth_test_margaret")));

        // Verify rejection with tampered JWT
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================================
    // 8. Access Token Expiration
    // =========================================================================
    @Test
    @DisplayName("8. Access Token Expiration: Expired JWT Rejected with HTTP 401")
    void test8_accessTokenExpiration() throws Exception {
        // Generate a token that expired 10 seconds ago
        String expiredToken = jwtTokenProvider.generateAccessTokenWithExpiry(
                999L,
                "auth_test_expired",
                Set.of("ROLE_USER"),
                -10000L
        );

        // Validation helper returns false for expired token
        assertThat(jwtTokenProvider.validateToken(expiredToken)).isFalse();

        // Protected endpoint must reject expired token with 401
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    // =========================================================================
    // 9. Successful Refresh-Token Rotation
    // =========================================================================
    @Test
    @DisplayName("9. Successful Refresh-Token Rotation: Replaced By Token Hash Linked, Old Revoked")
    void test9_successfulRefreshTokenRotation() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Claude Shannon",
                "auth_test_claude",
                "auth_test_claude@bell.com",
                "InformationTheory1!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // Login to acquire initial refresh token T1
        LoginRequest loginReq = new LoginRequest("auth_test_claude", "InformationTheory1!");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        Cookie t1Cookie = loginResult.getResponse().getCookie("questdsa_refresh_token");
        assertThat(t1Cookie).isNotNull();
        String rawT1 = t1Cookie.getValue();
        String hashT1 = tokenHashUtil.sha256Hex(rawT1);

        // Refresh with T1
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawT1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(cookie().exists("questdsa_refresh_token"))
                .andReturn();

        Cookie t2Cookie = refreshResult.getResponse().getCookie("questdsa_refresh_token");
        assertThat(t2Cookie).isNotNull();
        String rawT2 = t2Cookie.getValue();
        assertThat(rawT2).isNotEqualTo(rawT1);
        String hashT2 = tokenHashUtil.sha256Hex(rawT2);

        // Verify database state: T1 is revoked and replaced_by_token_hash links to T2
        RefreshToken storedT1 = refreshTokenRepository.findByTokenHash(hashT1).orElseThrow();
        assertThat(storedT1.isRevoked()).isTrue();
        assertThat(storedT1.getRevokedAt()).isNotNull();
        assertThat(storedT1.getReplacedByTokenHash()).isEqualTo(hashT2);

        // Verify database state: T2 is active and unrevoked
        RefreshToken storedT2 = refreshTokenRepository.findByTokenHash(hashT2).orElseThrow();
        assertThat(storedT2.isRevoked()).isFalse();
        assertThat(storedT2.getReplacedByTokenHash()).isNull();
    }

    // =========================================================================
    // 10. Rejection of Expired Refresh Tokens
    // =========================================================================
    @Test
    @DisplayName("10. Rejection of Expired Refresh Tokens: HTTP 401 Unauthorized")
    void test10_rejectionOfExpiredRefreshTokens() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "John von Neumann",
                "auth_test_neumann",
                "auth_test_neumann@ias.edu",
                "GameTheory2026!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        User user = userRepository.findByUsername("auth_test_neumann").orElseThrow();

        // Create an expired refresh token in DB
        String rawExpiredToken = tokenHashUtil.generateSecureRandomToken();
        String expiredHash = tokenHashUtil.sha256Hex(rawExpiredToken);
        Instant pastExpiry = Instant.now().minusSeconds(7200); // 2 hours ago

        RefreshToken expiredEntity = new RefreshToken(user, expiredHash, pastExpiry);
        refreshTokenRepository.save(expiredEntity);

        // Attempt refresh with expired token
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawExpiredToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("expired")));

        // Verify expired token is marked revoked
        RefreshToken refreshedRecord = refreshTokenRepository.findByTokenHash(expiredHash).orElseThrow();
        assertThat(refreshedRecord.isRevoked()).isTrue();
    }

    // =========================================================================
    // 11. Rejection of Revoked Refresh Tokens
    // =========================================================================
    @Test
    @DisplayName("11. Rejection of Revoked Refresh Tokens: HTTP 401 Unauthorized")
    void test11_rejectionOfRevokedRefreshTokens() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Donald Knuth",
                "auth_test_knuth",
                "auth_test_knuth@stanford.edu",
                "ArtOfProgramming1!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        User user = userRepository.findByUsername("auth_test_knuth").orElseThrow();

        // Create a revoked token (e.g., from a past session or logout, without replacement)
        String rawRevokedToken = tokenHashUtil.generateSecureRandomToken();
        String revokedHash = tokenHashUtil.sha256Hex(rawRevokedToken);
        RefreshToken revokedEntity = new RefreshToken(user, revokedHash, Instant.now().plusSeconds(3600));
        revokedEntity.setRevoked(true);
        revokedEntity.setRevokedAt(Instant.now());
        refreshTokenRepository.save(revokedEntity);

        // Attempt refresh with revoked token
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawRevokedToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("revoked")));
    }

    // =========================================================================
    // 12. Refresh-Token Reuse Detection
    // =========================================================================
    @Test
    @DisplayName("12. Refresh-Token Reuse Detection: Replaying Old Rotated Token Revokes Entire Token Family")
    void test12_refreshTokenReuseDetection() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Edsger Dijkstra",
                "auth_test_dijkstra",
                "auth_test_dijkstra@utexas.edu",
                "ShortestPath2026!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        User user = userRepository.findByUsername("auth_test_dijkstra").orElseThrow();

        // 1. Initial Login -> Get Token A (TA)
        LoginRequest loginReq = new LoginRequest("auth_test_dijkstra", "ShortestPath2026!");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        String rawTokenA = loginResult.getResponse().getCookie("questdsa_refresh_token").getValue();

        // 2. Legitimate Rotation: Token A -> Token B (TB)
        MvcResult rotationResult = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawTokenA)))
                .andExpect(status().isOk())
                .andReturn();

        String rawTokenB = rotationResult.getResponse().getCookie("questdsa_refresh_token").getValue();
        String hashTokenB = tokenHashUtil.sha256Hex(rawTokenB);

        // Verify Token B is active
        RefreshToken storedTB = refreshTokenRepository.findByTokenHash(hashTokenB).orElseThrow();
        assertThat(storedTB.isRevoked()).isFalse();

        // 3. MALICIOUS ACTOR / REPLAY ATTACK: Attacker replays Token A
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawTokenA)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("reuse detected")));

        // 4. VERIFY REUSE DETECTION IMPACT: All tokens in the user's family have been revoked!
        RefreshToken reloadedTB = refreshTokenRepository.findByTokenHash(hashTokenB).orElseThrow();
        assertThat(reloadedTB.isRevoked()).isTrue();
        assertThat(reloadedTB.getRevokedAt()).isNotNull();

        // 5. Even legitimate Token B is now rejected because session family was compromised
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawTokenB)))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================================
    // 13. Logout and Token Revocation
    // =========================================================================
    @Test
    @DisplayName("13. Logout and Token Revocation: Token Revoked and Cookie Cleared")
    void test13_logoutAndTokenRevocation() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Tim Berners-Lee",
                "auth_test_timbl",
                "auth_test_timbl@w3c.org",
                "WorldWideWeb1989!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // Login
        LoginRequest loginReq = new LoginRequest("auth_test_timbl", "WorldWideWeb1989!");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        String rawToken = loginResult.getResponse().getCookie("questdsa_refresh_token").getValue();
        String tokenHash = tokenHashUtil.sha256Hex(rawToken);

        // Verify token is active in DB before logout
        RefreshToken beforeLogout = refreshTokenRepository.findByTokenHash(tokenHash).orElseThrow();
        assertThat(beforeLogout.isRevoked()).isFalse();

        // Logout
        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout")
                        .cookie(new Cookie("questdsa_refresh_token", rawToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(cookie().exists("questdsa_refresh_token"))
                .andExpect(cookie().maxAge("questdsa_refresh_token", 0))
                .andReturn();

        // Verify token in DB is marked revoked
        RefreshToken afterLogout = refreshTokenRepository.findByTokenHash(tokenHash).orElseThrow();
        assertThat(afterLogout.isRevoked()).isTrue();
        assertThat(afterLogout.getRevokedAt()).isNotNull();

        // Attempting to refresh with the logged-out token must fail
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("questdsa_refresh_token", rawToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("revoked")));
    }

    // =========================================================================
    // 14. Protected Endpoint Authorization
    // =========================================================================
    @Test
    @DisplayName("14. Protected Endpoint Authorization: Public vs Protected vs Unauthenticated")
    void test14_protectedEndpointAuthorization() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Linus Torvalds",
                "auth_test_linus",
                "auth_test_linus@kernel.org",
                "GitAndLinux2026!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // 14a. Public endpoint requires no credentials
        mockMvc.perform(get("/api/test/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", is("Hello Guest")));

        // 14b. Protected endpoint without token -> 401 Unauthorized
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("Unauthorized")));

        mockMvc.perform(get("/api/test/user"))
                .andExpect(status().isUnauthorized());

        // 14c. Protected endpoint with valid token -> 200 OK
        User user = userRepository.findByUsername("auth_test_linus").orElseThrow();
        String token = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), Set.of("ROLE_USER"));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.username", is("auth_test_linus")))
                .andExpect(jsonPath("$.data.email", is("auth_test_linus@kernel.org")));
    }

    // =========================================================================
    // 15. Role-Based Authorization
    // =========================================================================
    @Test
    @DisplayName("15. Role-Based Authorization: ROLE_USER vs ROLE_ADMIN Access Control")
    void test15_roleBasedAuthorization() throws Exception {
        // Create standard user with ROLE_USER
        RegisterRequest standardUserReq = new RegisterRequest(
                "Standard User",
                "auth_test_standard",
                "auth_test_standard@example.com",
                "StandardPass1!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(standardUserReq)))
                .andExpect(status().isCreated());

        User standardUser = userRepository.findByUsername("auth_test_standard").orElseThrow();
        String standardUserToken = jwtTokenProvider.generateAccessToken(
                standardUser.getId(),
                standardUser.getUsername(),
                Set.of("ROLE_USER")
        );

        // 15a. ROLE_USER accessing user-protected endpoint -> 200 OK
        mockMvc.perform(get("/api/test/user")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + standardUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", containsString("ROLE_USER access")));

        // 15b. ROLE_USER accessing admin-protected endpoint -> 403 Forbidden
        mockMvc.perform(get("/api/test/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + standardUserToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)))
                .andExpect(jsonPath("$.error", is("Forbidden")))
                .andExpect(jsonPath("$.message", containsString("permission")));

        // Create admin user with ROLE_ADMIN
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseThrow();
        Role userRole = roleRepository.findByName("ROLE_USER").orElseThrow();

        RegisterRequest adminUserReq = new RegisterRequest(
                "Admin User",
                "auth_test_admin",
                "auth_test_admin@example.com",
                "AdminPass123!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminUserReq)))
                .andExpect(status().isCreated());

        User adminUser = userRepository.findByUsername("auth_test_admin").orElseThrow();
        Set<Role> roles = new HashSet<>(adminUser.getRoles());
        roles.add(adminRole);
        adminUser.setRoles(roles);
        userRepository.save(adminUser);

        String adminUserToken = jwtTokenProvider.generateAccessToken(
                adminUser.getId(),
                adminUser.getUsername(),
                Set.of("ROLE_USER", "ROLE_ADMIN")
        );

        // 15c. ROLE_ADMIN accessing admin-protected endpoint -> 200 OK
        mockMvc.perform(get("/api/test/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", containsString("ROLE_ADMIN access")));

        // 15d. ROLE_ADMIN accessing user-protected endpoint -> 200 OK
        mockMvc.perform(get("/api/test/user")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }

    @Test
    @DisplayName("16. Login Rate Limiting: 5 Failed Attempts Triggers HTTP 429 Too Many Requests")
    void test16_loginRateLimiting() throws Exception {
        RegisterRequest regReq = new RegisterRequest(
                "Rate Limited User",
                "auth_rate_test",
                "auth_rate_test@example.com",
                "ValidPassword123!"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated());

        LoginRequest badLogin = new LoginRequest("auth_rate_test", "WrongPassword123!");

        // 5 bad attempts -> 401 Unauthorized
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(badLogin)))
                    .andExpect(status().isUnauthorized());
        }

        // 6th attempt -> 429 Too Many Requests
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error", is("Too Many Requests")))
                .andExpect(jsonPath("$.message", containsString("Too many failed login attempts")));
    }
}
