package com.questdsa.dto;

import java.util.List;

public record FocusAnalyticsResponse(
        long totalSessions,
        long totalDurationSeconds,
        double averageDurationSeconds,
        List<DailyFocusDto> dailyFocusTrends
) {}
