package com.questdsa.dto;

import java.time.Instant;

public record XpTransactionResponse(
        String id,
        String type,
        int amount,
        String description,
        Integer questionId,
        Integer challengeDay,
        Instant createdAt
) {}
