package com.questdsa.dto.battle;

public record UserRatingStatsResponse(
        Long userId,
        String username,
        int rating,
        int peakRating,
        String tier,
        int wins,
        int losses,
        int draws,
        int winStreak,
        int highestWinStreak,
        double winRate
) {}
