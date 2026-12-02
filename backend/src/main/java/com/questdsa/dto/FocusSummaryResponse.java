package com.questdsa.dto;

public class FocusSummaryResponse {

    private long totalFocusSessions;
    private long totalFocusTime;
    private long completedSessions;
    private long averageSessionDuration;
    private long dailyFocusTime;

    public FocusSummaryResponse() {}

    public FocusSummaryResponse(long totalFocusSessions, long totalFocusTime, long completedSessions,
                                long averageSessionDuration, long dailyFocusTime) {
        this.totalFocusSessions = totalFocusSessions;
        this.totalFocusTime = totalFocusTime;
        this.completedSessions = completedSessions;
        this.averageSessionDuration = averageSessionDuration;
        this.dailyFocusTime = dailyFocusTime;
    }

    public long getTotalFocusSessions() { return totalFocusSessions; }
    public void setTotalFocusSessions(long totalFocusSessions) { this.totalFocusSessions = totalFocusSessions; }

    public long getTotalFocusTime() { return totalFocusTime; }
    public void setTotalFocusTime(long totalFocusTime) { this.totalFocusTime = totalFocusTime; }

    public long getCompletedSessions() { return completedSessions; }
    public void setCompletedSessions(long completedSessions) { this.completedSessions = completedSessions; }

    public long getAverageSessionDuration() { return averageSessionDuration; }
    public void setAverageSessionDuration(long averageSessionDuration) { this.averageSessionDuration = averageSessionDuration; }

    public long getDailyFocusTime() { return dailyFocusTime; }
    public void setDailyFocusTime(long dailyFocusTime) { this.dailyFocusTime = dailyFocusTime; }
}
