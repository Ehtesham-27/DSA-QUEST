package com.questdsa.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "challenge_day_questions")
public class ChallengeDayQuestion {

    @EmbeddedId
    private ChallengeDayQuestionId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("dayNumber")
    @JoinColumn(name = "day_number", nullable = false)
    private ChallengeDay challengeDay;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("questionId")
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    public ChallengeDayQuestion() {}

    public ChallengeDayQuestion(ChallengeDay challengeDay, Question question, int displayOrder) {
        this.challengeDay = challengeDay;
        this.question = question;
        this.displayOrder = displayOrder;
        this.id = new ChallengeDayQuestionId(challengeDay.getDayNumber(), question.getId());
    }

    public ChallengeDayQuestionId getId() { return id; }
    public void setId(ChallengeDayQuestionId id) { this.id = id; }

    public ChallengeDay getChallengeDay() { return challengeDay; }
    public void setChallengeDay(ChallengeDay challengeDay) { this.challengeDay = challengeDay; }

    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
