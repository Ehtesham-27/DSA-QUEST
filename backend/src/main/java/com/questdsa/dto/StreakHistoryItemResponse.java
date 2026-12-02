package com.questdsa.dto;

import java.time.LocalDate;

public record StreakHistoryItemResponse(
        LocalDate date,
        int questionsCompleted,
        int xpEarned
) {}
