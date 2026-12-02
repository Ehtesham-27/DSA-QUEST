package com.questdsa.dto;

public record DifficultyProgressDto(
        String difficulty,
        long total,
        long completed,
        long remaining,
        double percentage
) {}
