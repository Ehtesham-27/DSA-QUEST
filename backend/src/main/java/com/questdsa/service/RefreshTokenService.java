package com.questdsa.service;

import com.questdsa.entity.User;

public interface RefreshTokenService {

    record RotationResult(User user, String newRawRefreshToken) {}

    String createRefreshToken(User user);

    RotationResult rotateRefreshToken(String rawRefreshToken);

    void revokeToken(String rawRefreshToken);

    void revokeAllUserTokens(Long userId);
}
