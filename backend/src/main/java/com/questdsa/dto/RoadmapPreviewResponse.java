package com.questdsa.dto;

import java.time.LocalDate;
import java.util.Map;

public class RoadmapPreviewResponse {
    private int durationDays;
    private LocalDate startDate;
    private LocalDate targetEndDate;
    private int totalQuestions;
    private double dailyAverage;
    private int minDailyQuestions;
    private int maxDailyQuestions;
    private Map<String, Integer> topicDistribution;
    private Map<String, Integer> difficultyDistribution;

    public RoadmapPreviewResponse() {}

    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getTargetEndDate() { return targetEndDate; }
    public void setTargetEndDate(LocalDate targetEndDate) { this.targetEndDate = targetEndDate; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public double getDailyAverage() { return dailyAverage; }
    public void setDailyAverage(double dailyAverage) { this.dailyAverage = dailyAverage; }

    public int getMinDailyQuestions() { return minDailyQuestions; }
    public void setMinDailyQuestions(int minDailyQuestions) { this.minDailyQuestions = minDailyQuestions; }

    public int getMaxDailyQuestions() { return maxDailyQuestions; }
    public void setMaxDailyQuestions(int maxDailyQuestions) { this.maxDailyQuestions = maxDailyQuestions; }

    public Map<String, Integer> getTopicDistribution() { return topicDistribution; }
    public void setTopicDistribution(Map<String, Integer> topicDistribution) { this.topicDistribution = topicDistribution; }

    public Map<String, Integer> getDifficultyDistribution() { return difficultyDistribution; }
    public void setDifficultyDistribution(Map<String, Integer> difficultyDistribution) { this.difficultyDistribution = difficultyDistribution; }
}
