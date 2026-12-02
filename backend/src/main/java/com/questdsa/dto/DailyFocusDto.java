package com.questdsa.dto;

import java.time.LocalDate;

public record DailyFocusDto(
        LocalDate date,
        int sessionCount,
        long durationSeconds
) {}
