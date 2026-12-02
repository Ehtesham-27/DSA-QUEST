package com.questdsa.dto;

import java.time.LocalDate;

public record WeeklyAnalyticsResponse(
        LocalDate weekStartDate,
        LocalDate weekEndDate,
        int questionsCompleted,
        int xpEarned,
        long focusDurationSeconds
) {}
