package com.questdsa.dto;

import java.util.List;

public class ChallengeDayResponse {

    private Integer dayNumber;
    private String title;
    private String description;
    private int targetQuestionsCount;
    private String status; // "locked" | "upcoming" | "active" | "completed" | "missed"
    private int completedQuestionsCount;
    private int totalQuestionsCount;
    @com.fasterxml.jackson.annotation.JsonProperty("isCompleted")
    private boolean isCompleted;

    private List<ChallengeQuestionDetailResponse> questions;

    public ChallengeDayResponse() {}

    public ChallengeDayResponse(Integer dayNumber, String title, String description, int targetQuestionsCount,
                                String status, int completedQuestionsCount, int totalQuestionsCount,
                                boolean isCompleted, List<ChallengeQuestionDetailResponse> questions) {
        this.dayNumber = dayNumber;
        this.title = title;
        this.description = description;
        this.targetQuestionsCount = targetQuestionsCount;
        this.status = status;
        this.completedQuestionsCount = completedQuestionsCount;
        this.totalQuestionsCount = totalQuestionsCount;
        this.isCompleted = isCompleted;
        this.questions = questions;
    }

    public Integer getDayNumber() { return dayNumber; }
    public void setDayNumber(Integer dayNumber) { this.dayNumber = dayNumber; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getTargetQuestionsCount() { return targetQuestionsCount; }
    public void setTargetQuestionsCount(int targetQuestionsCount) { this.targetQuestionsCount = targetQuestionsCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getCompletedQuestionsCount() { return completedQuestionsCount; }
    public void setCompletedQuestionsCount(int completedQuestionsCount) { this.completedQuestionsCount = completedQuestionsCount; }

    public int getTotalQuestionsCount() { return totalQuestionsCount; }
    public void setTotalQuestionsCount(int totalQuestionsCount) { this.totalQuestionsCount = totalQuestionsCount; }

    @com.fasterxml.jackson.annotation.JsonProperty("isCompleted")
    public boolean isCompleted() { return isCompleted; }

    @com.fasterxml.jackson.annotation.JsonProperty("isCompleted")
    public void setCompleted(boolean completed) { isCompleted = completed; }

    @com.fasterxml.jackson.annotation.JsonProperty("completed")
    public boolean getCompleted() { return isCompleted; }

    public List<ChallengeQuestionDetailResponse> getQuestions() { return questions; }
    public void setQuestions(List<ChallengeQuestionDetailResponse> questions) { this.questions = questions; }
}
