package com.questdsa.dto;

public class StartFocusSessionRequest {

    private Integer questionId;
    private String sessionType;

    public StartFocusSessionRequest() {}

    public StartFocusSessionRequest(Integer questionId, String sessionType) {
        this.questionId = questionId;
        this.sessionType = sessionType;
    }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public String getSessionType() { return sessionType; }
    public void setSessionType(String sessionType) { this.sessionType = sessionType; }
}
