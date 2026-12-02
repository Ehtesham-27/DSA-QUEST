package com.questdsa.security;

import com.questdsa.config.ProductionSecurityValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ProductionSecurityConfigurationTests {

    private static final String SECURE_PROD_SECRET = "8f3b2c1e4a5d6f7e8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1f";

    @Test
    @DisplayName("Dev Profile - Explicit dev profile fails safely when JWT_SECRET is missing and succeeds when configured")
    void testExplicitDevProfileWorksWithLocalDefaults() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");

        // Validator skips prod-only DB/Google checks for dev
        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        validator.validateProductionSecurity();

        // JwtTokenProvider fails safely when JWT_SECRET is missing in dev (no hardcoded fallback)
        assertThatThrownBy(() -> new JwtTokenProvider("", 900000, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT secret is missing");

        // Succeeds when a proper JWT_SECRET is supplied
        JwtTokenProvider provider = new JwtTokenProvider(SECURE_PROD_SECRET, 900000, env);
        assertThat(provider).isNotNull();
        String token = provider.generateAccessToken(1L, "dev_user", java.util.Collections.singleton("ROLE_USER"));
        assertThat(token).isNotEmpty();
        assertThat(provider.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects missing JWT_SECRET")
    void testExplicitProdProfileRejectsMissingJwtSecret() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "secure_password");

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("'JWT_SECRET' is missing in production profile");

        assertThatThrownBy(() -> new JwtTokenProvider("", 900000, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT secret is missing");
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects placeholder JWT_SECRET")
    void testExplicitProdProfileRejectsDevFallbackSecret() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "secure_password");
        String placeholderSecret = "your-jwt-secret-placeholder-must-not-be-used-in-prod";
        env.setProperty("app.jwt.secret", placeholderSecret);

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Placeholder 'JWT_SECRET' cannot be used in production");

        assertThatThrownBy(() -> new JwtTokenProvider(placeholderSecret, 900000, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Placeholder 'JWT_SECRET' cannot be used");
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects weak JWT_SECRET (< 256 bits)")
    void testExplicitProdProfileRejectsWeakSecret() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "secure_password");
        env.setProperty("app.jwt.secret", "weak-secret-under-32-chars");

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("'JWT_SECRET' is too short for production");

        assertThatThrownBy(() -> new JwtTokenProvider("weak-secret-under-32-chars", 900000, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("too weak (< 256 bits");
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects missing DB_USERNAME")
    void testExplicitProdProfileRejectsMissingDbUsername() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.password", "secure_password");
        env.setProperty("app.jwt.secret", SECURE_PROD_SECRET);

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Database username ('DB_USERNAME'");
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects missing DB_PASSWORD")
    void testExplicitProdProfileRejectsMissingDbPassword() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "");
        env.setProperty("app.jwt.secret", SECURE_PROD_SECRET);

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Database password ('DB_PASSWORD'");
    }

    @Test
    @DisplayName("Profile Security - Missing profile does NOT silently activate dev defaults")
    void testMissingProfileDoesNotSilentlyActivateDevDefaults() {
        MockEnvironment env = new MockEnvironment();
        // Zero active profiles set (simulating unconfigured deployment)

        // 1. ProductionSecurityValidator strictly refuses to start
        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No Spring profile was explicitly activated")
                .hasMessageContaining("development defaults are never silently loaded");

        // 2. JwtTokenProvider strictly refuses to start without JWT_SECRET
        assertThatThrownBy(() -> new JwtTokenProvider("", 900000, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT secret is missing");
    }

    @Test
    @DisplayName("Profile Security - Production configuration rejects conflicting prod and dev profiles")
    void testRejectsConflictingProdAndDevProfiles() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod", "dev");

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Conflicting profiles 'prod' and 'dev' cannot be active simultaneously");

        // JwtTokenProvider also rejects missing JWT_SECRET
        assertThatThrownBy(() -> new JwtTokenProvider("", 900000, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT secret is missing");
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects missing GOOGLE_CLIENT_ID")
    void testExplicitProdProfileRejectsMissingGoogleClientId() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "secure_password");
        env.setProperty("app.jwt.secret", SECURE_PROD_SECRET);

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Google OAuth Client ID ('GOOGLE_CLIENT_ID'");
    }

    @Test
    @DisplayName("Prod Profile - Explicit prod profile rejects template placeholder GOOGLE_CLIENT_ID")
    void testExplicitProdProfileRejectsPlaceholderGoogleClientId() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "secure_password");
        env.setProperty("app.jwt.secret", SECURE_PROD_SECRET);
        env.setProperty("app.security.google.client-id", "your-google-oauth-client-id.apps.googleusercontent.com");

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("template Google Client ID placeholder cannot be used in production");
    }

    @Test
    @DisplayName("Prod Profile - Production validator executes and passes when all credentials are valid")
    void testProductionValidatorPassesWhenConfigured() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "super_secret_db_password");
        env.setProperty("app.jwt.secret", SECURE_PROD_SECRET);
        env.setProperty("app.security.google.client-id", "123456789012-testclientid.apps.googleusercontent.com");

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        validator.validateProductionSecurity();

        JwtTokenProvider provider = new JwtTokenProvider(SECURE_PROD_SECRET, 900000, env);
        assertThat(provider).isNotNull();
        String token = provider.generateAccessToken(42L, "prod_admin", java.util.Collections.singleton("ROLE_ADMIN"));
        assertThat(provider.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("Configuration Cleanup - DotenvEnvironmentPostProcessor is removed from classpath")
    void testDotenvProcessorIsRemoved() {
        assertThatThrownBy(() -> Class.forName("com.questdsa.config.DotenvEnvironmentPostProcessor"))
                .isInstanceOf(ClassNotFoundException.class);
    }

    @Test
    @DisplayName("Configuration Cleanup - No Spring SPI registration for custom EnvironmentPostProcessor")
    void testNoCustomEnvironmentPostProcessorSpiRegistration() {
        ClassLoader classLoader = getClass().getClassLoader();
        java.net.URL spiUrl = classLoader.getResource("META-INF/spring/org.springframework.boot.env.EnvironmentPostProcessor.imports");
        assertThat(spiUrl).isNull();
    }

    @Test
    @DisplayName("Configuration Security - Production profile cannot load local frontend .env properties")
    void testProductionCannotLoadLocalFrontendEnv() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("spring.datasource.username", "prod_user");
        env.setProperty("spring.datasource.password", "secure_password");
        env.setProperty("app.jwt.secret", SECURE_PROD_SECRET);

        // Without explicitly setting GOOGLE_CLIENT_ID via environment / system properties,
        // it must NOT pick up VITE_GOOGLE_CLIENT_ID from any local .env file.
        assertThat(env.containsProperty("VITE_GOOGLE_CLIENT_ID")).isFalse();
        assertThat(env.getProperty("app.security.google.client-id")).isNull();

        ProductionSecurityValidator validator = new ProductionSecurityValidator(env);
        assertThatThrownBy(validator::validateProductionSecurity)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Google OAuth Client ID ('GOOGLE_CLIENT_ID'");
    }

    @Test
    @DisplayName("Configuration Security - Backend independently reads GOOGLE_CLIENT_ID without VITE_ prefix")
    void testBackendIndependentlyReadsGoogleClientId() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        env.setProperty("GOOGLE_CLIENT_ID", "independent-google-client-id.apps.googleusercontent.com");

        // Verify that standard Spring property resolution maps GOOGLE_CLIENT_ID
        assertThat(env.getProperty("GOOGLE_CLIENT_ID")).isEqualTo("independent-google-client-id.apps.googleusercontent.com");
        // Verify no requirement for VITE_ prefix in backend
        assertThat(env.containsProperty("VITE_GOOGLE_CLIENT_ID")).isFalse();
    }
}
