package com.questdsa.service;

import com.questdsa.dto.*;

import java.time.LocalDate;
import java.util.List;

public interface AnalyticsService {

    AnalyticsOverviewResponse getOverview(Long userId);

    List<DailyAnalyticsResponse> getDailyAnalytics(Long userId, LocalDate startDate, LocalDate endDate);

    List<WeeklyAnalyticsResponse> getWeeklyAnalytics(Long userId, Integer weeks);

    List<MonthlyAnalyticsResponse> getMonthlyAnalytics(Long userId, Integer months);

    DifficultyAnalyticsResponse getDifficultyAnalytics(Long userId);

    TopicAnalyticsResponse getTopicAnalytics(Long userId);

    FocusAnalyticsResponse getFocusAnalytics(Long userId);
}
