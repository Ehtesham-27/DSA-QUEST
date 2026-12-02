package com.questdsa.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.dto.GoogleAuthRequest;
import com.questdsa.dto.LoginRequest;
import com.questdsa.dto.RegisterRequest;
import com.questdsa.entity.Role;
import com.questdsa.entity.User;
import com.questdsa.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class GoogleAuthIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'gtest_%' OR email LIKE '%@gtest.com')");
        jdbcTemplate.update("DELETE FROM user_settings WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'gtest_%' OR email LIKE '%@gtest.com')");
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'gtest_%' OR email LIKE '%@gtest.com')");
        jdbcTemplate.update("DELETE FROM users WHERE username LIKE 'gtest_%' OR email LIKE '%@gtest.com'");
    }

    @Test
    @DisplayName("Google Auth - New user registration via Google creates account with safe defaults")
    void testGoogleAuthNewUserRegistration() throws Exception {
        String mockToken = "test-mock-google:sub-gtest-001:newuser@gtest.com:Gtest Newbie";
        GoogleAuthRequest request = new GoogleAuthRequest(mockToken);

        MvcResult result = mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("newuser@gtest.com"))
                .andExpect(header().exists("Set-Cookie"))
                .andReturn();

        // Verify user in database
        Optional<User> userOpt = userRepository.findByEmail("newuser@gtest.com");
        assertThat(userOpt).isPresent();
        User user = userOpt.get();
        assertThat(user.getGoogleId()).isEqualTo("sub-gtest-001");
        assertThat(user.getPasswordHash()).isNull(); // OAuth users have no password
        assertThat(user.getSettings()).isNotNull();
    }

    @Test
    @DisplayName("Google Auth - Existing Google user logs in seamlessly")
    void testGoogleAuthExistingUserLogin() throws Exception {
        String mockToken = "test-mock-google:sub-gtest-002:returning@gtest.com:Returning User";
        GoogleAuthRequest request = new GoogleAuthRequest(mockToken);

        // 1. Initial sign in (registration)
        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        // 2. Second sign in (login)
        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("returning@gtest.com"));
    }

    @Test
    @DisplayName("Google Auth - Account linking required when email exists with local password")
    void testGoogleAuthRequiresAccountLinkingWhenEmailExists() throws Exception {
        // Register an existing user with email and password
        RegisterRequest register = new RegisterRequest("Existing User", "gtest_exist", "existing@gtest.com", "Password@123");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        // Attempt Google Sign-In with same email, no linkPassword
        String mockToken = "test-mock-google:sub-gtest-003:existing@gtest.com:Existing User";
        GoogleAuthRequest googleReq = new GoogleAuthRequest(mockToken);

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(googleReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Account Linking Required"))
                .andExpect(jsonPath("$.errors.code").value("ACCOUNT_LINKING_REQUIRED"))
                .andExpect(jsonPath("$.errors.email").value("existing@gtest.com"));

        // Verify account is NOT linked
        User user = userRepository.findByEmail("existing@gtest.com").orElseThrow();
        assertThat(user.getGoogleId()).isNull();
    }

    @Test
    @DisplayName("Google Auth - Account linking fails with incorrect password")
    void testGoogleAuthFailsWithIncorrectLinkingPassword() throws Exception {
        RegisterRequest register = new RegisterRequest("Existing User", "gtest_exist2", "existing2@gtest.com", "Password@123");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        String mockToken = "test-mock-google:sub-gtest-004:existing2@gtest.com:Existing User";
        GoogleAuthRequest googleReq = new GoogleAuthRequest(mockToken, "WrongPassword@123");

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(googleReq)))
                .andExpect(status().isUnauthorized());

        User user = userRepository.findByEmail("existing2@gtest.com").orElseThrow();
        assertThat(user.getGoogleId()).isNull();
    }

    @Test
    @DisplayName("Google Auth - Account linking succeeds with correct password")
    void testGoogleAuthSucceedsWithCorrectLinkingPassword() throws Exception {
        RegisterRequest register = new RegisterRequest("Existing User", "gtest_exist3", "existing3@gtest.com", "Password@123");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        String mockToken = "test-mock-google:sub-gtest-005:existing3@gtest.com:Existing User";
        GoogleAuthRequest googleReq = new GoogleAuthRequest(mockToken, "Password@123");

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(googleReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.email").value("existing3@gtest.com"));

        // Verify googleId is now linked
        User user = userRepository.findByEmail("existing3@gtest.com").orElseThrow();
        assertThat(user.getGoogleId()).isEqualTo("sub-gtest-005");

        // Subsequent Google login without linkPassword works directly
        GoogleAuthRequest subsequentReq = new GoogleAuthRequest(mockToken);
        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(subsequentReq)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Google Auth - Standard password login on Google-only user is rejected safely")
    void testGoogleOnlyUserCannotLoginWithNullPassword() throws Exception {
        String mockToken = "test-mock-google:sub-gtest-006:googleonly@gtest.com:Google Only";
        GoogleAuthRequest request = new GoogleAuthRequest(mockToken);

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        // Attempt normal password login
        LoginRequest loginRequest = new LoginRequest("googleonly@gtest.com", "anyPassword");
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Google Auth - Invalid or expired token is rejected")
    void testGoogleAuthRejectsInvalidTokens() throws Exception {
        GoogleAuthRequest invalidReq = new GoogleAuthRequest("test-mock-google:invalid:bad@gtest.com:Bad");
        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isUnauthorized());

        GoogleAuthRequest expiredReq = new GoogleAuthRequest("test-mock-google:expired:exp@gtest.com:Exp");
        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(expiredReq)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Google Auth - Mock Google tokens are strictly rejected in production profile")
    void testMockGoogleTokenRejectedInProductionProfile() {
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment();
        env.setActiveProfiles("prod");
        GoogleTokenVerifierImpl verifier = new GoogleTokenVerifierImpl(
                "123456789012-testclientid.apps.googleusercontent.com",
                objectMapper,
                env
        );

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                verifier.verifyToken("test-mock-google:sub-123:test@gmail.com:Test User")
        ).isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class)
         .hasMessageContaining("Invalid or expired Google ID token");
    }

    @Test
    @DisplayName("Google Auth - Verifier correctly captures and exposes configured client ID")
    void testGoogleTokenVerifierCapturesConfiguredClientId() {
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment();
        env.setActiveProfiles("dev");
        String clientId = "123456789012-testclientid.apps.googleusercontent.com";
        GoogleTokenVerifierImpl verifier = new GoogleTokenVerifierImpl(
                clientId,
                objectMapper,
                env
        );

        assertThat(verifier.getConfiguredClientId()).isEqualTo(clientId);
    }
}
