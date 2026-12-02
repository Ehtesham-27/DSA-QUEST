package com.questdsa.dto;

public record XpResponse(
        int totalXp,
        int currentLevel,
        String levelName,
        int xpInCurrentLevel,
        int xpForNextLevel,
        double progressToNextLevel,
        Integer nextLevel,
        String nextLevelName
) {}
