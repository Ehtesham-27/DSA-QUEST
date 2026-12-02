package com.questdsa.dto;

import java.time.LocalDate;

public class ChallengeProgressResponse {

    private int totalDays;
    private int completedDays;
    private Integer currentDay;
    private int totalQuestions;
    private int completedQuestions;
    private int remainingQuestions;
    private double completionPercentage;
    private LocalDate startDate;
    private int daysRemaining;

    public ChallengeProgressResponse() {}

    public ChallengeProgressResponse(int totalDays, int completedDays, Integer currentDay, int totalQuestions,
                                     int completedQuestions, int remainingQuestions, double completionPercentage,
                                     LocalDate startDate, int daysRemaining) {
        this.totalDays = totalDays;
        this.completedDays = completedDays;
        this.currentDay = currentDay;
        this.totalQuestions = totalQuestions;
        this.completedQuestions = completedQuestions;
        this.remainingQuestions = remainingQuestions;
        this.completionPercentage = completionPercentage;
        this.startDate = startDate;
        this.daysRemaining = daysRemaining;
    }

    public int getTotalDays() { return totalDays; }
    public void setTotalDays(int totalDays) { this.totalDays = totalDays; }

    public int getCompletedDays() { return completedDays; }
    public void setCompletedDays(int completedDays) { this.completedDays = completedDays; }

    public Integer getCurrentDay() { return currentDay; }
    public void setCurrentDay(Integer currentDay) { this.currentDay = currentDay; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public int getCompletedQuestions() { return completedQuestions; }
    public void setCompletedQuestions(int completedQuestions) { this.completedQuestions = completedQuestions; }

    public int getRemainingQuestions() { return remainingQuestions; }
    public void setRemainingQuestions(int remainingQuestions) { this.remainingQuestions = remainingQuestions; }

    public double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(double completionPercentage) { this.completionPercentage = completionPercentage; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public int getDaysRemaining() { return daysRemaining; }
    public void setDaysRemaining(int daysRemaining) { this.daysRemaining = daysRemaining; }
}
