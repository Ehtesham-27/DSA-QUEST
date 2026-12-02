package com.questdsa.dto;

import java.time.LocalDate;

public record DailyAnalyticsResponse(
        LocalDate date,
        int questionsCompleted,
        int xpEarned,
        long focusDurationSeconds
) {}
