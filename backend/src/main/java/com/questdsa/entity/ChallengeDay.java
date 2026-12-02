package com.questdsa.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "challenge_days")
public class ChallengeDay {

    @Id
    @Column(name = "day_number")
    private Integer dayNumber;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 255)
    private String description;

    @Column(name = "target_questions_count", nullable = false)
    private int targetQuestionsCount = 6;

    @OneToMany(mappedBy = "challengeDay", fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<ChallengeDayQuestion> questions = new ArrayList<>();

    public ChallengeDay() {}

    public ChallengeDay(Integer dayNumber, String title, String description, int targetQuestionsCount) {
        this.dayNumber = dayNumber;
        this.title = title;
        this.description = description;
        this.targetQuestionsCount = targetQuestionsCount;
    }

    public Integer getDayNumber() { return dayNumber; }
    public void setDayNumber(Integer dayNumber) { this.dayNumber = dayNumber; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getTargetQuestionsCount() { return targetQuestionsCount; }
    public void setTargetQuestionsCount(int targetQuestionsCount) { this.targetQuestionsCount = targetQuestionsCount; }

    public List<ChallengeDayQuestion> getQuestions() { return questions; }
    public void setQuestions(List<ChallengeDayQuestion> questions) { this.questions = questions; }
}
