package com.questdsa.dto;

public record MonthlyAnalyticsResponse(
        String yearMonth,
        int questionsCompleted,
        int xpEarned,
        long focusDurationSeconds
) {}
