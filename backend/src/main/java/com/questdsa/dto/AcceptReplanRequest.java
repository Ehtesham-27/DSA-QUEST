package com.questdsa.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public class AcceptReplanRequest {

    @NotBlank(message = "Reason for schedule adjustment is required")
    private String reason;

    private Integer revisedDailyTarget; // e.g. 5 questions/day

    private LocalDate revisedTargetEndDate; // or new target end date

    private Integer extendDays; // or extend by N days

    public AcceptReplanRequest() {}

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Integer getRevisedDailyTarget() { return revisedDailyTarget; }
    public void setRevisedDailyTarget(Integer revisedDailyTarget) { this.revisedDailyTarget = revisedDailyTarget; }

    public LocalDate getRevisedTargetEndDate() { return revisedTargetEndDate; }
    public void setRevisedTargetEndDate(LocalDate revisedTargetEndDate) { this.revisedTargetEndDate = revisedTargetEndDate; }

    public Integer getExtendDays() { return extendDays; }
    public void setExtendDays(Integer extendDays) { this.extendDays = extendDays; }
}
