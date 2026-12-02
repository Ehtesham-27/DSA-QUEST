package com.questdsa.dto;

public record AnalyticsOverviewResponse(
        long totalQuestions,
        long completedQuestions,
        long remainingQuestions,
        double completionPercentage,
        int totalXp,
        int currentStreak,
        int longestStreak,
        long totalFocusTimeSeconds
) {}
