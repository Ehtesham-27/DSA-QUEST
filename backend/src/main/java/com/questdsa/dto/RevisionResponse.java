package com.questdsa.dto;

import com.questdsa.entity.Question;
import com.questdsa.entity.RevisionStatus;

import java.time.Instant;
import java.time.LocalDate;

public class RevisionResponse {

    private String id;
    private Integer questionId;
    private String problemName;
    private String topic;
    private Question.Difficulty difficulty;
    private RevisionStatus status;
    private LocalDate scheduledDate;
    private Instant completedDate;
    private String mistakes;
    private String correctApproach;
    private int attemptCount;
    private Instant createdAt;
    private Instant updatedAt;

    public RevisionResponse() {}

    public RevisionResponse(String id, Integer questionId, String problemName, String topic,
                            Question.Difficulty difficulty, RevisionStatus status,
                            LocalDate scheduledDate, Instant completedDate, String mistakes,
                            String correctApproach, int attemptCount, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.questionId = questionId;
        this.problemName = problemName;
        this.topic = topic;
        this.difficulty = difficulty;
        this.status = status;
        this.scheduledDate = scheduledDate;
        this.completedDate = completedDate;
        this.mistakes = mistakes;
        this.correctApproach = correctApproach;
        this.attemptCount = attemptCount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public String getProblemName() { return problemName; }
    public void setProblemName(String problemName) { this.problemName = problemName; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public Question.Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Question.Difficulty difficulty) { this.difficulty = difficulty; }

    public RevisionStatus getStatus() { return status; }
    public void setStatus(RevisionStatus status) { this.status = status; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public Instant getCompletedDate() { return completedDate; }
    public void setCompletedDate(Instant completedDate) { this.completedDate = completedDate; }

    public String getMistakes() { return mistakes; }
    public void setMistakes(String mistakes) { this.mistakes = mistakes; }

    public String getCorrectApproach() { return correctApproach; }
    public void setCorrectApproach(String correctApproach) { this.correctApproach = correctApproach; }

    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
