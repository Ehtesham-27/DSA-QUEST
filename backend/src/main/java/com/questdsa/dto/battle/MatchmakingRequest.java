package com.questdsa.dto.battle;

import com.questdsa.entity.battle.BattleDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MatchmakingRequest(
        @NotBlank(message = "Language is required")
        String language,

        @NotNull(message = "Difficulty is required")
        BattleDifficulty difficulty,

        int durationSeconds
) {}
