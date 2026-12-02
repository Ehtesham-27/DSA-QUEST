package com.questdsa.dto;

import com.questdsa.entity.ProgressStatus;

import java.time.Instant;
import java.time.LocalDate;

public class QuestionProgressResponse {

    private Long id;
    private Integer questionId;
    private ProgressStatus status;
    private String notes;
    private int attempts;
    private int timeSpentSeconds;
    private LocalDate dateSolved;
    private boolean markedForRevision;
    private boolean markedForReattempt;
    private Instant createdAt;
    private Instant updatedAt;

    public QuestionProgressResponse() {}

    public QuestionProgressResponse(Long id, Integer questionId, ProgressStatus status, String notes,
                                    int attempts, int timeSpentSeconds, LocalDate dateSolved,
                                    boolean markedForRevision, boolean markedForReattempt,
                                    Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.questionId = questionId;
        this.status = status;
        this.notes = notes;
        this.attempts = attempts;
        this.timeSpentSeconds = timeSpentSeconds;
        this.dateSolved = dateSolved;
        this.markedForRevision = markedForRevision;
        this.markedForReattempt = markedForReattempt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static QuestionProgressResponse defaultForQuestion(Integer questionId) {
        return new QuestionProgressResponse(
                null,
                questionId,
                ProgressStatus.NOT_STARTED,
                null,
                0,
                0,
                null,
                false,
                false,
                null,
                null
        );
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }

    public int getTimeSpentSeconds() { return timeSpentSeconds; }
    public void setTimeSpentSeconds(int timeSpentSeconds) { this.timeSpentSeconds = timeSpentSeconds; }

    public LocalDate getDateSolved() { return dateSolved; }
    public void setDateSolved(LocalDate dateSolved) { this.dateSolved = dateSolved; }

    public boolean isMarkedForRevision() { return markedForRevision; }
    public void setMarkedForRevision(boolean markedForRevision) { this.markedForRevision = markedForRevision; }

    public boolean isMarkedForReattempt() { return markedForReattempt; }
    public void setMarkedForReattempt(boolean markedForReattempt) { this.markedForReattempt = markedForReattempt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
