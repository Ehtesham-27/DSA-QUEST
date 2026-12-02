package com.questdsa.dto.battle;

import com.questdsa.entity.battle.BattleDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BattleCreateRequest(
        @NotBlank(message = "Invitee username is required")
        String inviteeUsername,

        @NotNull(message = "Difficulty is required")
        BattleDifficulty difficulty,

        @NotBlank(message = "Language is required")
        String language,

        int durationSeconds,

        Long problemId
) {}
