package com.questdsa.dto;

import java.time.Instant;

public record AchievementResponse(
        String id,
        String name,
        String description,
        String badgeIcon,
        String colorHex,
        int xpReward,
        String criteria,
        int displayOrder,
        boolean unlocked,
        Instant unlockedAt,
        int currentProgress,
        int targetProgress,
        double progressPercentage
) {}
