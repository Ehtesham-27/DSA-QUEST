package com.questdsa.dto.battle;

import jakarta.validation.constraints.NotBlank;

public record BattleSubmitRequest(
        @NotBlank(message = "Language is required")
        String language,

        @NotBlank(message = "Source code is required")
        String sourceCode
) {}
