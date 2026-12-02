package com.questdsa.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Component
public class GoogleTokenVerifierImpl implements GoogleTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(GoogleTokenVerifierImpl.class);
    private static final String GOOGLE_TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private final String configuredClientId;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final boolean isDevOrTest;

    @Autowired
    public GoogleTokenVerifierImpl(
            @Value("${app.security.google.client-id:}") String configuredClientId,
            ObjectMapper objectMapper,
            Environment environment) {
        this(configuredClientId, objectMapper, environment, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build());
    }

    GoogleTokenVerifierImpl(
            String configuredClientId,
            ObjectMapper objectMapper,
            Environment environment,
            HttpClient httpClient) {
        this.configuredClientId = configuredClientId != null ? configuredClientId.trim() : "";
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        List<String> activeProfiles = environment != null ? Arrays.asList(environment.getActiveProfiles()) : List.of();
        this.isDevOrTest = (activeProfiles.contains("dev") || activeProfiles.contains("test")) && !activeProfiles.contains("prod");

        if (!this.configuredClientId.isEmpty()) {
            String suffix = this.configuredClientId.length() > 8
                    ? this.configuredClientId.substring(this.configuredClientId.length() - 8)
                    : this.configuredClientId;
            log.info("Initialized GoogleTokenVerifier with client ID audience validation (ID ending in ...{})", suffix);
        } else {
            log.info("Initialized GoogleTokenVerifier without client ID audience constraint");
        }
    }

    public String getConfiguredClientId() {
        return configuredClientId;
    }

    @Override
    public GoogleUserInfo verifyToken(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new BadCredentialsException("Google ID token cannot be empty");
        }

        // Support test/mock tokens strictly for deterministic testing in dev/test profiles
        if (idToken.startsWith("test-mock-google:")) {
            if (!isDevOrTest) {
                log.warn("Mock Google tokens are strictly prohibited outside development and test environments");
                throw new BadCredentialsException("Invalid or expired Google ID token");
            }
            return parseMockToken(idToken);
        }

        try {
            String encodedToken = URLEncoder.encode(idToken.trim(), StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GOOGLE_TOKENINFO_URL + encodedToken))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.warn("Google tokeninfo returned HTTP {}: {}", response.statusCode(), response.body());
                throw new BadCredentialsException("Invalid or expired Google ID token");
            }

            JsonNode payload = objectMapper.readTree(response.body());

            // 1. Verify sub (Google's unique subject identifier)
            String sub = payload.path("sub").asText(null);
            if (sub == null || sub.isBlank()) {
                throw new BadCredentialsException("Google token missing 'sub' claim");
            }

            // 2. Verify email & email_verified
            String email = payload.path("email").asText(null);
            if (email == null || email.isBlank()) {
                throw new BadCredentialsException("Google token missing 'email' claim");
            }
            boolean emailVerified = payload.path("email_verified").asBoolean(false) ||
                    "true".equalsIgnoreCase(payload.path("email_verified").asText());
            if (!emailVerified) {
                throw new BadCredentialsException("Google account email is not verified");
            }

            // 3. Verify issuer
            String iss = payload.path("iss").asText("");
            if (!"accounts.google.com".equals(iss) && !"https://accounts.google.com".equals(iss)) {
                throw new BadCredentialsException("Invalid Google token issuer: " + iss);
            }

            // 4. Verify audience (if client ID is configured)
            if (!configuredClientId.isEmpty()) {
                String aud = payload.path("aud").asText("");
                if (!configuredClientId.equals(aud)) {
                    log.warn("Audience mismatch: expected '{}', got '{}'", configuredClientId, aud);
                    throw new BadCredentialsException("Google token audience mismatch");
                }
            }

            // 5. Verify expiration
            long expSeconds = payload.path("exp").asLong(0);
            if (expSeconds * 1000L <= System.currentTimeMillis()) {
                throw new BadCredentialsException("Google ID token has expired");
            }

            String name = payload.path("name").asText(email.split("@")[0]);
            String picture = payload.path("picture").asText(null);

            return new GoogleUserInfo(sub, email, emailVerified, name, picture);

        } catch (BadCredentialsException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to verify Google ID token", e);
            throw new BadCredentialsException("Google ID token verification failed: " + e.getMessage());
        }
    }

    private GoogleUserInfo parseMockToken(String mockToken) {
        // Format: test-mock-google:sub:email:name
        String[] parts = mockToken.split(":");
        String sub = parts.length > 1 && !parts[1].isBlank() ? parts[1] : "google-sub-mock-123";
        String email = parts.length > 2 && !parts[2].isBlank() ? parts[2] : "mockuser@gmail.com";
        String name = parts.length > 3 && !parts[3].isBlank() ? parts[3] : "Mock Google User";

        if ("invalid".equalsIgnoreCase(sub)) {
            throw new BadCredentialsException("Invalid Google ID token");
        }
        if ("expired".equalsIgnoreCase(sub)) {
            throw new BadCredentialsException("Google ID token has expired");
        }
        if ("unverified".equalsIgnoreCase(sub)) {
            throw new BadCredentialsException("Google account email is not verified");
        }

        return new GoogleUserInfo(sub, email, true, name, null);
    }
}
