package com.questdsa.dto;

import java.time.Instant;

public class FocusSessionResponse {

    private String id;
    private Integer questionId;
    private String problemName;
    private Instant startedAt;
    private Instant endedAt;
    private int durationSeconds;
    private String sessionType;
    private boolean completed;
    private Instant createdAt;

    public FocusSessionResponse() {}

    public FocusSessionResponse(String id, Integer questionId, String problemName, Instant startedAt,
                                Instant endedAt, int durationSeconds, String sessionType,
                                boolean completed, Instant createdAt) {
        this.id = id;
        this.questionId = questionId;
        this.problemName = problemName;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.durationSeconds = durationSeconds;
        this.sessionType = sessionType;
        this.completed = completed;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public String getProblemName() { return problemName; }
    public void setProblemName(String problemName) { this.problemName = problemName; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }

    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }

    public String getSessionType() { return sessionType; }
    public void setSessionType(String sessionType) { this.sessionType = sessionType; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
