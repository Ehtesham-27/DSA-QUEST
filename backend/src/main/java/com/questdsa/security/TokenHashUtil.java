package com.questdsa.security;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Component
public class TokenHashUtil {

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates a cryptographically secure random opaque token (64 bytes, URL-safe Base64 without padding).
     */
    public String generateSecureRandomToken() {
        byte[] randomBytes = new byte[64];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    /**
     * Computes the SHA-256 hash of a raw token string and returns it as a 64-character lowercase hex string.
     */
    public String sha256Hex(String rawToken) {
        if (rawToken == null) {
            throw new IllegalArgumentException("Token cannot be null");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Verifies if a raw token matches a stored SHA-256 hex hash using constant-time comparison.
     */
    public boolean verifyToken(String rawToken, String expectedHexHash) {
        if (rawToken == null || expectedHexHash == null) {
            return false;
        }
        String computedHexHash = sha256Hex(rawToken);
        return MessageDigest.isEqual(
            computedHexHash.getBytes(StandardCharsets.UTF_8),
            expectedHexHash.getBytes(StandardCharsets.UTF_8)
        );
    }
}
