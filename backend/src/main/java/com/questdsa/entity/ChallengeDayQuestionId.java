package com.questdsa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ChallengeDayQuestionId implements Serializable {

    @Column(name = "day_number")
    private Integer dayNumber;

    @Column(name = "question_id")
    private Integer questionId;

    public ChallengeDayQuestionId() {}

    public ChallengeDayQuestionId(Integer dayNumber, Integer questionId) {
        this.dayNumber = dayNumber;
        this.questionId = questionId;
    }

    public Integer getDayNumber() { return dayNumber; }
    public void setDayNumber(Integer dayNumber) { this.dayNumber = dayNumber; }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ChallengeDayQuestionId that = (ChallengeDayQuestionId) o;
        return Objects.equals(dayNumber, that.dayNumber) && Objects.equals(questionId, that.questionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dayNumber, questionId);
    }
}
