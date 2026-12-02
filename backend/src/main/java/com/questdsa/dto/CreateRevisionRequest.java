package com.questdsa.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class CreateRevisionRequest {

    @NotNull(message = "Question ID is required")
    private Integer questionId;

    private LocalDate scheduledDate;
    private String mistakes;
    private String correctApproach;

    public CreateRevisionRequest() {}

    public CreateRevisionRequest(Integer questionId, LocalDate scheduledDate, String mistakes, String correctApproach) {
        this.questionId = questionId;
        this.scheduledDate = scheduledDate;
        this.mistakes = mistakes;
        this.correctApproach = correctApproach;
    }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public String getMistakes() { return mistakes; }
    public void setMistakes(String mistakes) { this.mistakes = mistakes; }

    public String getCorrectApproach() { return correctApproach; }
    public void setCorrectApproach(String correctApproach) { this.correctApproach = correctApproach; }
}
