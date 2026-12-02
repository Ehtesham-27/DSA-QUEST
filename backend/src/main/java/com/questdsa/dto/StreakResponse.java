package com.questdsa.dto;

import java.time.LocalDate;

public record StreakResponse(
        int currentStreak,
        int longestStreak,
        LocalDate lastActiveDate,
        boolean todayCompleted,
        int todayQuestionsCompleted,
        int dailyGoal,
        long totalActiveDays
) {}
