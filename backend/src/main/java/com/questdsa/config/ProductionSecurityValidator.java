package com.questdsa.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;

@Component
public class ProductionSecurityValidator {

    private static final Logger log = LoggerFactory.getLogger(ProductionSecurityValidator.class);
    private final Environment environment;

    public ProductionSecurityValidator(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validateProductionSecurity() {
        String[] activeProfilesArray = environment.getActiveProfiles();
        List<String> activeProfiles = Arrays.asList(activeProfilesArray);

        // 1. Guard against unprofiled execution in deployed environments:
        // A deployed environment without an explicit profile must not start, to prevent silent fallback or misconfiguration.
        if (activeProfiles.isEmpty()) {
            throw new IllegalStateException(
                "CRITICAL SECURITY CONFIGURATION ERROR: No Spring profile was explicitly activated. " +
                "You must explicitly specify an active profile (e.g. '--spring.profiles.active=dev' for local development " +
                "or 'SPRING_PROFILES_ACTIVE=prod' for production deployment). " +
                "To prevent accidental credential leakage, development defaults are never silently loaded."
            );
        }

        // 2. Guard against mutually conflicting profiles (e.g. activating both prod and dev):
        if (activeProfiles.contains("prod") && activeProfiles.contains("dev")) {
            throw new IllegalStateException(
                "CRITICAL SECURITY CONFIGURATION ERROR: Conflicting profiles 'prod' and 'dev' cannot be active simultaneously."
            );
        }

        boolean isProd = activeProfiles.contains("prod");
        if (!isProd) {
            log.info("Non-production profile active: {}. Strict production credential checks bypassed.", activeProfiles);
            return;
        }

        log.info("Validating production environment security configuration...");

        // 3. Verify DB_USERNAME
        String dbUser = environment.getProperty("spring.datasource.username");
        if (dbUser == null || dbUser.isBlank()) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: Database username ('DB_USERNAME' / 'spring.datasource.username') is missing in production profile.");
        }

        // 4. Verify DB_PASSWORD
        String dbPassword = environment.getProperty("spring.datasource.password");
        if (dbPassword == null || dbPassword.isBlank()) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: Database password ('DB_PASSWORD' / 'spring.datasource.password') is missing or blank in production profile. Silent fallback to empty password is prohibited.");
        }

        // 5. Verify JWT_SECRET
        String jwtSecret = environment.getProperty("app.jwt.secret");
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: 'JWT_SECRET' is missing in production profile.");
        }
        if (jwtSecret.trim().contains("your-jwt-secret")) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: Placeholder 'JWT_SECRET' cannot be used in production.");
        }
        if (jwtSecret.trim().length() < 32) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: 'JWT_SECRET' is too short for production (must be at least 32 characters / 256 bits).");
        }

        // 6. Verify GOOGLE_CLIENT_ID in production
        String googleClientId = environment.getProperty("app.security.google.client-id");
        if (googleClientId == null || googleClientId.isBlank()) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: Google OAuth Client ID ('GOOGLE_CLIENT_ID' / 'app.security.google.client-id') is missing in production profile.");
        }
        if (googleClientId.contains("your-google-oauth-client-id")) {
            throw new IllegalStateException("CRITICAL SECURITY CONFIGURATION ERROR: The example template Google Client ID placeholder cannot be used in production.");
        }

        log.info("Production Google OAuth Client ID is validated for token audience validation.");

        log.info("Production security configuration successfully validated: required credentials and secrets are present.");
    }
}
