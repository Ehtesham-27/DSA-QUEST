package com.questdsa.dto;

public record AchievementSummaryResponse(
        int totalAchievements,
        int unlockedCount,
        int lockedCount,
        double completionPercentage,
        int totalXpEarned
) {}
