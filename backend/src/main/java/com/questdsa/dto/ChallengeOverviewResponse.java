package com.questdsa.dto;

import java.time.LocalDate;

public class ChallengeOverviewResponse {

    private LocalDate startDate;
    private Integer currentDay;
    private String status;
    private int totalDays;
    private int completedDays;
    private int totalQuestions;
    private int completedQuestions;
    private int remainingQuestions;
    private double completionPercentage;
    private int dailyGoal;

    public ChallengeOverviewResponse() {}

    public ChallengeOverviewResponse(LocalDate startDate, Integer currentDay, String status, int totalDays,
                                     int completedDays, int totalQuestions, int completedQuestions,
                                     int remainingQuestions, double completionPercentage, int dailyGoal) {
        this.startDate = startDate;
        this.currentDay = currentDay;
        this.status = status;
        this.totalDays = totalDays;
        this.completedDays = completedDays;
        this.totalQuestions = totalQuestions;
        this.completedQuestions = completedQuestions;
        this.remainingQuestions = remainingQuestions;
        this.completionPercentage = completionPercentage;
        this.dailyGoal = dailyGoal;
    }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public Integer getCurrentDay() { return currentDay; }
    public void setCurrentDay(Integer currentDay) { this.currentDay = currentDay; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getTotalDays() { return totalDays; }
    public void setTotalDays(int totalDays) { this.totalDays = totalDays; }

    public int getCompletedDays() { return completedDays; }
    public void setCompletedDays(int completedDays) { this.completedDays = completedDays; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public int getCompletedQuestions() { return completedQuestions; }
    public void setCompletedQuestions(int completedQuestions) { this.completedQuestions = completedQuestions; }

    public int getRemainingQuestions() { return remainingQuestions; }
    public void setRemainingQuestions(int remainingQuestions) { this.remainingQuestions = remainingQuestions; }

    public double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(double completionPercentage) { this.completionPercentage = completionPercentage; }

    public int getDailyGoal() { return dailyGoal; }
    public void setDailyGoal(int dailyGoal) { this.dailyGoal = dailyGoal; }
}
