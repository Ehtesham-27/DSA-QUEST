package com.questdsa.dto;

import com.questdsa.entity.ProgressStatus;
import jakarta.validation.constraints.Min;

public class UpdateQuestionProgressRequest {

    private ProgressStatus status;
    private String notes;

    @Min(value = 0, message = "Attempts must be greater than or equal to 0")
    private Integer attempts;

    @Min(value = 0, message = "Time spent in seconds must be greater than or equal to 0")
    private Integer timeSpentSeconds;

    private Boolean markedForRevision;
    private Boolean markedForReattempt;

    public UpdateQuestionProgressRequest() {}

    public UpdateQuestionProgressRequest(ProgressStatus status, String notes, Integer attempts,
                                        Integer timeSpentSeconds, Boolean markedForRevision, Boolean markedForReattempt) {
        this.status = status;
        this.notes = notes;
        this.attempts = attempts;
        this.timeSpentSeconds = timeSpentSeconds;
        this.markedForRevision = markedForRevision;
        this.markedForReattempt = markedForReattempt;
    }

    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Integer getAttempts() { return attempts; }
    public void setAttempts(Integer attempts) { this.attempts = attempts; }

    public Integer getTimeSpentSeconds() { return timeSpentSeconds; }
    public void setTimeSpentSeconds(Integer timeSpentSeconds) { this.timeSpentSeconds = timeSpentSeconds; }

    public Boolean getMarkedForRevision() { return markedForRevision; }
    public void setMarkedForRevision(Boolean markedForRevision) { this.markedForRevision = markedForRevision; }

    public Boolean getMarkedForReattempt() { return markedForReattempt; }
    public void setMarkedForReattempt(Boolean markedForReattempt) { this.markedForReattempt = markedForReattempt; }
}
