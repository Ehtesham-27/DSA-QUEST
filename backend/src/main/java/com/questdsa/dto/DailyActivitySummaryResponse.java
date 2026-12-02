package com.questdsa.dto;

public class DailyActivitySummaryResponse {

    private long totalActiveDays;
    private int currentStreak;
    private int maxStreak;
    private long totalQuestionsCompleted;
    private long totalXpEarned;
    private int todayQuestionsCompleted;

    public DailyActivitySummaryResponse() {}

    public DailyActivitySummaryResponse(long totalActiveDays, int currentStreak, int maxStreak,
                                        long totalQuestionsCompleted, long totalXpEarned,
                                        int todayQuestionsCompleted) {
        this.totalActiveDays = totalActiveDays;
        this.currentStreak = currentStreak;
        this.maxStreak = maxStreak;
        this.totalQuestionsCompleted = totalQuestionsCompleted;
        this.totalXpEarned = totalXpEarned;
        this.todayQuestionsCompleted = todayQuestionsCompleted;
    }

    public long getTotalActiveDays() { return totalActiveDays; }
    public void setTotalActiveDays(long totalActiveDays) { this.totalActiveDays = totalActiveDays; }

    public int getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }

    public int getMaxStreak() { return maxStreak; }
    public void setMaxStreak(int maxStreak) { this.maxStreak = maxStreak; }

    public long getTotalQuestionsCompleted() { return totalQuestionsCompleted; }
    public void setTotalQuestionsCompleted(long totalQuestionsCompleted) { this.totalQuestionsCompleted = totalQuestionsCompleted; }

    public long getTotalXpEarned() { return totalXpEarned; }
    public void setTotalXpEarned(long totalXpEarned) { this.totalXpEarned = totalXpEarned; }

    public int getTodayQuestionsCompleted() { return todayQuestionsCompleted; }
    public void setTodayQuestionsCompleted(int todayQuestionsCompleted) { this.todayQuestionsCompleted = todayQuestionsCompleted; }
}
