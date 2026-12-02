package com.questdsa.dto;

import com.questdsa.entity.RevisionStatus;
import java.time.LocalDate;

public class UpdateRevisionRequest {

    private LocalDate scheduledDate;
    private String mistakes;
    private String correctApproach;
    private RevisionStatus status;
    private Integer attemptCount;

    public UpdateRevisionRequest() {}

    public UpdateRevisionRequest(LocalDate scheduledDate, String mistakes, String correctApproach,
                                 RevisionStatus status, Integer attemptCount) {
        this.scheduledDate = scheduledDate;
        this.mistakes = mistakes;
        this.correctApproach = correctApproach;
        this.status = status;
        this.attemptCount = attemptCount;
    }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public String getMistakes() { return mistakes; }
    public void setMistakes(String mistakes) { this.mistakes = mistakes; }

    public String getCorrectApproach() { return correctApproach; }
    public void setCorrectApproach(String correctApproach) { this.correctApproach = correctApproach; }

    public RevisionStatus getStatus() { return status; }
    public void setStatus(RevisionStatus status) { this.status = status; }

    public Integer getAttemptCount() { return attemptCount; }
    public void setAttemptCount(Integer attemptCount) { this.attemptCount = attemptCount; }
}
