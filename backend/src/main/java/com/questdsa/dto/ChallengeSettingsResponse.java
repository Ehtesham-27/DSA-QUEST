package com.questdsa.dto;

import java.time.LocalDate;

public class ChallengeSettingsResponse {

    private LocalDate challengeStartDate;
    private int dailyGoal;
    private String timezone;

    public ChallengeSettingsResponse() {}

    public ChallengeSettingsResponse(LocalDate challengeStartDate, int dailyGoal, String timezone) {
        this.challengeStartDate = challengeStartDate;
        this.dailyGoal = dailyGoal;
        this.timezone = timezone;
    }

    public LocalDate getChallengeStartDate() { return challengeStartDate; }
    public void setChallengeStartDate(LocalDate challengeStartDate) { this.challengeStartDate = challengeStartDate; }

    public int getDailyGoal() { return dailyGoal; }
    public void setDailyGoal(int dailyGoal) { this.dailyGoal = dailyGoal; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
}
