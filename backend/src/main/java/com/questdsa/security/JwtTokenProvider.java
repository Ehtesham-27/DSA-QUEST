package com.questdsa.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Set;

@Component
public class JwtTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);

    private final SecretKey key;
    private final long accessTokenExpirationMs;

    public JwtTokenProvider(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.access-token-expiration-ms:900000}") long accessTokenExpirationMs,
            Environment environment) {

        List<String> activeProfiles = Arrays.asList(environment.getActiveProfiles());
        boolean isExplicitDevOrTest = (activeProfiles.contains("dev") || activeProfiles.contains("test"))
                && !activeProfiles.contains("prod");

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("CRITICAL SECURITY ERROR: JWT secret is missing. The application refuses to start without 'JWT_SECRET'.");
        }
        String trimmedSecret = secret.trim();
        if (trimmedSecret.contains("your-jwt-secret")) {
            throw new IllegalStateException("CRITICAL SECURITY ERROR: Placeholder 'JWT_SECRET' cannot be used.");
        }
        if (trimmedSecret.length() < 32) {
            throw new IllegalStateException("CRITICAL SECURITY ERROR: 'JWT_SECRET' is too weak (< 256 bits / 32 characters). A cryptographically secure secret is required.");
        }

        SecretKey computedKey;
        try {
            byte[] decoded = Decoders.BASE64.decode(trimmedSecret);
            if (decoded.length >= 32) {
                computedKey = Keys.hmacShaKeyFor(decoded);
            } else {
                computedKey = Keys.hmacShaKeyFor(trimmedSecret.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            computedKey = Keys.hmacShaKeyFor(trimmedSecret.getBytes(StandardCharsets.UTF_8));
        }

        if (computedKey.getEncoded().length < 32) {
            throw new IllegalStateException("CRITICAL SECURITY ERROR: Computed JWT key length is under 256 bits (32 bytes). Refusing to start.");
        }

        this.key = computedKey;
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        log.info("Initialized JwtTokenProvider with {} bit key in [{}] environment",
                computedKey.getEncoded().length * 8, isExplicitDevOrTest ? "development/test" : "production");
    }

    public String generateAccessToken(Long userId, String username, Set<String> roles) {
        return generateAccessTokenWithExpiry(userId, username, roles, this.accessTokenExpirationMs);
    }

    public String generateAccessTokenWithExpiry(Long userId, String username, Set<String> roles, long expirationMs) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }

    public Claims getClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getUsernameFromToken(String token) {
        return getClaimsFromToken(token).getSubject();
    }

    public Long getUserIdFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.get("userId", Long.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.get("roles", List.class);
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            return true;
        } catch (ExpiredJwtException ex) {
            log.debug("JWT token is expired: {}", ex.getMessage());
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Invalid JWT token: {}", ex.getMessage());
        }
        return false;
    }

    public long getAccessTokenExpirationMs() {
        return accessTokenExpirationMs;
    }
}
