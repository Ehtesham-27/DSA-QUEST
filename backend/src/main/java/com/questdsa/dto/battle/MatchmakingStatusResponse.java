package com.questdsa.dto.battle;

public record MatchmakingStatusResponse(
        boolean queued,
        boolean matched,
        Long battleId,
        String battleCode,
        String language,
        String difficulty,
        int durationSeconds
) {}
