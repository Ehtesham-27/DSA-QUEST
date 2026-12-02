package com.questdsa.dto;

import java.time.LocalDate;

public class DailyActivityResponse {

    private Long id;
    private LocalDate activityDate;
    private int questionsCompleted;
    private int xpEarned;
    private boolean streakMaintained;

    public DailyActivityResponse() {}

    public DailyActivityResponse(Long id, LocalDate activityDate, int questionsCompleted, int xpEarned, boolean streakMaintained) {
        this.id = id;
        this.activityDate = activityDate;
        this.questionsCompleted = questionsCompleted;
        this.xpEarned = xpEarned;
        this.streakMaintained = streakMaintained;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getActivityDate() { return activityDate; }
    public void setActivityDate(LocalDate activityDate) { this.activityDate = activityDate; }

    public int getQuestionsCompleted() { return questionsCompleted; }
    public void setQuestionsCompleted(int questionsCompleted) { this.questionsCompleted = questionsCompleted; }

    public int getXpEarned() { return xpEarned; }
    public void setXpEarned(int xpEarned) { this.xpEarned = xpEarned; }

    public boolean isStreakMaintained() { return streakMaintained; }
    public void setStreakMaintained(boolean streakMaintained) { this.streakMaintained = streakMaintained; }
}
