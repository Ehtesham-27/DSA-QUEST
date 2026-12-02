package com.questdsa.dto;

public record DifficultyAnalyticsResponse(
        DifficultyProgressDto easy,
        DifficultyProgressDto medium,
        DifficultyProgressDto hard
) {}
