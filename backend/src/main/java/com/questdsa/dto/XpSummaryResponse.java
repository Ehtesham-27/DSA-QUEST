package com.questdsa.dto;

public record XpSummaryResponse(
        int totalXp,
        int currentLevel,
        String levelName,
        long totalTransactions,
        int questionXp,
        int bonusXp,
        int todayXp
) {}
