package com.questdsa.service;

import com.questdsa.dto.DailyActivityResponse;
import com.questdsa.dto.DailyActivitySummaryResponse;

import java.time.LocalDate;
import java.util.List;

public interface DailyActivityService {
    List<DailyActivityResponse> getUserActivity(Long userId);
    DailyActivityResponse getTodayActivity(Long userId);
    DailyActivitySummaryResponse getActivitySummary(Long userId);
    void recordQuestionCompleted(Long userId, LocalDate dateSolved);
    void recordQuestionUncompleted(Long userId, LocalDate dateSolved);
}
