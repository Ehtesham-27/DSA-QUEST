package com.questdsa.dto;

import java.time.LocalDate;

public class ReplanProposalResponse {
    private Long roadmapId;
    private int currentScheduleVersion;
    private int completedQuestions;
    private int remainingQuestions;
    private int remainingDaysCurrentPlan;
    private double currentActualDailyPace;
    private String statusAssessment; // AHEAD, BEHIND, CRITICAL_BEHIND, ON_TRACK
    private String proposalMessage;
    
    // Suggested Option A: Keep target date, adjust daily target
    private Integer suggestedNewDailyTarget;
    
    // Suggested Option B: Keep reasonable workload, extend target end date
    private LocalDate suggestedNewTargetEndDate;
    private Integer suggestedExtensionDays;

    public ReplanProposalResponse() {}

    public Long getRoadmapId() { return roadmapId; }
    public void setRoadmapId(Long roadmapId) { this.roadmapId = roadmapId; }

    public int getCurrentScheduleVersion() { return currentScheduleVersion; }
    public void setCurrentScheduleVersion(int currentScheduleVersion) { this.currentScheduleVersion = currentScheduleVersion; }

    public int getCompletedQuestions() { return completedQuestions; }
    public void setCompletedQuestions(int completedQuestions) { this.completedQuestions = completedQuestions; }

    public int getRemainingQuestions() { return remainingQuestions; }
    public void setRemainingQuestions(int remainingQuestions) { this.remainingQuestions = remainingQuestions; }

    public int getRemainingDaysCurrentPlan() { return remainingDaysCurrentPlan; }
    public void setRemainingDaysCurrentPlan(int remainingDaysCurrentPlan) { this.remainingDaysCurrentPlan = remainingDaysCurrentPlan; }

    public double getCurrentActualDailyPace() { return currentActualDailyPace; }
    public void setCurrentActualDailyPace(double currentActualDailyPace) { this.currentActualDailyPace = currentActualDailyPace; }

    public String getStatusAssessment() { return statusAssessment; }
    public void setStatusAssessment(String statusAssessment) { this.statusAssessment = statusAssessment; }

    public String getProposalMessage() { return proposalMessage; }
    public void setProposalMessage(String proposalMessage) { this.proposalMessage = proposalMessage; }

    public Integer getSuggestedNewDailyTarget() { return suggestedNewDailyTarget; }
    public void setSuggestedNewDailyTarget(Integer suggestedNewDailyTarget) { this.suggestedNewDailyTarget = suggestedNewDailyTarget; }

    public LocalDate getSuggestedNewTargetEndDate() { return suggestedNewTargetEndDate; }
    public void setSuggestedNewTargetEndDate(LocalDate suggestedNewTargetEndDate) { this.suggestedNewTargetEndDate = suggestedNewTargetEndDate; }

    public Integer getSuggestedExtensionDays() { return suggestedExtensionDays; }
    public void setSuggestedExtensionDays(Integer suggestedExtensionDays) { this.suggestedExtensionDays = suggestedExtensionDays; }
}
