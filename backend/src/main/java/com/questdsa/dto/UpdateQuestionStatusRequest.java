package com.questdsa.dto;

import com.questdsa.entity.ProgressStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateQuestionStatusRequest {

    @NotNull(message = "Status is required")
    private ProgressStatus status;

    public UpdateQuestionStatusRequest() {}

    public UpdateQuestionStatusRequest(ProgressStatus status) {
        this.status = status;
    }

    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }
}
