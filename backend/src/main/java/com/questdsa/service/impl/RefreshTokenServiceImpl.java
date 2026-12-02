package com.questdsa.service.impl;

import com.questdsa.entity.RefreshToken;
import com.questdsa.entity.User;
import com.questdsa.exception.TokenRefreshException;
import com.questdsa.exception.TokenReuseException;
import com.questdsa.repository.RefreshTokenRepository;
import com.questdsa.security.TokenHashUtil;
import com.questdsa.service.RefreshTokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenServiceImpl.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenHashUtil tokenHashUtil;
    private final long refreshTokenExpirationMs;

    public RefreshTokenServiceImpl(
            RefreshTokenRepository refreshTokenRepository,
            TokenHashUtil tokenHashUtil,
            @Value("${app.jwt.refresh-token-expiration-ms:604800000}") long refreshTokenExpirationMs) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenHashUtil = tokenHashUtil;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    @Override
    public String createRefreshToken(User user) {
        String rawToken = tokenHashUtil.generateSecureRandomToken();
        String tokenHash = tokenHashUtil.sha256Hex(rawToken);
        Instant expiryDate = Instant.now().plusMillis(refreshTokenExpirationMs);

        RefreshToken refreshToken = new RefreshToken(user, tokenHash, expiryDate);
        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    @Override
    @Transactional(noRollbackFor = {TokenReuseException.class, TokenRefreshException.class})
    public RotationResult rotateRefreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.trim().isEmpty()) {
            throw new TokenRefreshException("Refresh token is missing");
        }

        String presentedHash = tokenHashUtil.sha256Hex(rawRefreshToken);
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(presentedHash)
                .orElseThrow(() -> new TokenRefreshException("Invalid refresh token"));

        User user = storedToken.getUser();

        // 1. REUSE DETECTION: If this token was already replaced by another token,
        // it means an already-rotated token is being presented again!
        if (storedToken.getReplacedByTokenHash() != null) {
            log.warn("SECURITY ALERT: Refresh token reuse detected for user ID {} (token ID {}). Revoking all active tokens.",
                    user.getId(), storedToken.getId());

            // Invalidate the entire token family / all user refresh tokens
            refreshTokenRepository.revokeAllByUserId(user.getId(), Instant.now());

            throw new TokenReuseException("Refresh token reuse detected. All active sessions have been revoked for your security. Please log in again.");
        }

        // 2. REVOCATION CHECK: If the token was revoked (e.g. by logout or manual revocation)
        if (storedToken.isRevoked()) {
            log.info("Refresh token is revoked for user ID {}", user.getId());
            throw new TokenRefreshException("Refresh token has been revoked. Please log in again.");
        }

        // 3. EXPIRATION CHECK
        if (storedToken.isExpired()) {
            storedToken.setRevoked(true);
            storedToken.setRevokedAt(Instant.now());
            refreshTokenRepository.save(storedToken);

            log.info("Refresh token expired for user ID {}", user.getId());
            throw new TokenRefreshException("Refresh token has expired. Please log in again.");
        }

        // 3. TOKEN ROTATION: Issue replacement token and link chain
        String newRawToken = tokenHashUtil.generateSecureRandomToken();
        String newTokenHash = tokenHashUtil.sha256Hex(newRawToken);
        Instant newExpiryDate = Instant.now().plusMillis(refreshTokenExpirationMs);

        RefreshToken replacementToken = new RefreshToken(user, newTokenHash, newExpiryDate);
        refreshTokenRepository.save(replacementToken);

        // Invalidate old token and link to replacement
        storedToken.setRevoked(true);
        storedToken.setRevokedAt(Instant.now());
        storedToken.setReplacedByTokenHash(newTokenHash);
        refreshTokenRepository.save(storedToken);

        log.debug("Rotated refresh token for user ID {}", user.getId());
        return new RotationResult(user, newRawToken);
    }

    @Override
    public void revokeToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.trim().isEmpty()) {
            return;
        }
        String tokenHash = tokenHashUtil.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
                log.info("Revoked refresh token for user ID {}", token.getUser().getId());
            }
        });
    }

    @Override
    public void revokeAllUserTokens(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId, Instant.now());
        log.info("Revoked all active refresh tokens for user ID {}", userId);
    }
}
