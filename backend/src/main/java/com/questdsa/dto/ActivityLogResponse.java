package com.questdsa.dto;

import java.time.Instant;

public record ActivityLogResponse(
        String id,
        String activityType,
        String description,
        Integer questionId,
        String achievementId,
        Instant createdAt
) {}
