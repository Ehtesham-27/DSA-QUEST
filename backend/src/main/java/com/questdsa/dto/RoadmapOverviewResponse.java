package com.questdsa.dto;

import java.time.LocalDate;

public class RoadmapOverviewResponse {
    private Long id;
    private String name;
    private int durationDays;
    private LocalDate startDate;
    private LocalDate targetEndDate;
    private String status;
    private String timezone;
    private int totalQuestions;
    private int completedQuestions;
    private int remainingQuestions;
    private double progressPercentage;
    private int currentDayNumber;
    private int plannedToDate;
    private int paceVariance; // >0 ahead of schedule, <0 behind schedule
    private String paceStatus; // AHEAD, ON_TRACK, BEHIND
    private String paceMessage;
    private int todayPlannedCount;
    private int todayCompletedCount;
    private int scheduleVersion;
    private LocalDate projectedFinishDate;

    public RoadmapOverviewResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getTargetEndDate() { return targetEndDate; }
    public void setTargetEndDate(LocalDate targetEndDate) { this.targetEndDate = targetEndDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public int getCompletedQuestions() { return completedQuestions; }
    public void setCompletedQuestions(int completedQuestions) { this.completedQuestions = completedQuestions; }

    public int getRemainingQuestions() { return remainingQuestions; }
    public void setRemainingQuestions(int remainingQuestions) { this.remainingQuestions = remainingQuestions; }

    public double getProgressPercentage() { return progressPercentage; }
    public void setProgressPercentage(double progressPercentage) { this.progressPercentage = progressPercentage; }

    public int getCurrentDayNumber() { return currentDayNumber; }
    public void setCurrentDayNumber(int currentDayNumber) { this.currentDayNumber = currentDayNumber; }

    public int getPlannedToDate() { return plannedToDate; }
    public void setPlannedToDate(int plannedToDate) { this.plannedToDate = plannedToDate; }

    public int getPaceVariance() { return paceVariance; }
    public void setPaceVariance(int paceVariance) { this.paceVariance = paceVariance; }

    public String getPaceStatus() { return paceStatus; }
    public void setPaceStatus(String paceStatus) { this.paceStatus = paceStatus; }

    public String getPaceMessage() { return paceMessage; }
    public void setPaceMessage(String paceMessage) { this.paceMessage = paceMessage; }

    public int getTodayPlannedCount() { return todayPlannedCount; }
    public void setTodayPlannedCount(int todayPlannedCount) { this.todayPlannedCount = todayPlannedCount; }

    public int getTodayCompletedCount() { return todayCompletedCount; }
    public void setTodayCompletedCount(int todayCompletedCount) { this.todayCompletedCount = todayCompletedCount; }

    public int getScheduleVersion() { return scheduleVersion; }
    public void setScheduleVersion(int scheduleVersion) { this.scheduleVersion = scheduleVersion; }

    public LocalDate getProjectedFinishDate() { return projectedFinishDate; }
    public void setProjectedFinishDate(LocalDate projectedFinishDate) { this.projectedFinishDate = projectedFinishDate; }
}
