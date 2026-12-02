package com.questdsa.dto.battle;

public record BattleLeaderboardEntry(
        Long userId,
        String username,
        String fullName,
        String avatar,
        int rating,
        int wins,
        int losses,
        int draws,
        int winStreak,
        int peakRating,
        int rank
) {}
