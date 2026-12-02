package com.questdsa.dto;

import java.time.LocalDate;

public class UserSettingsDto {

    private String theme;
    private boolean soundEffects;
    private boolean reducedMotion;
    private boolean notifications;
    private String timezone;
    private LocalDate challengeStartDate;
    private int dailyGoal;

    public UserSettingsDto() {}

    public UserSettingsDto(String theme, boolean soundEffects, boolean reducedMotion,
                           boolean notifications, String timezone, LocalDate challengeStartDate, int dailyGoal) {
        this.theme = theme;
        this.soundEffects = soundEffects;
        this.reducedMotion = reducedMotion;
        this.notifications = notifications;
        this.timezone = timezone;
        this.challengeStartDate = challengeStartDate;
        this.dailyGoal = dailyGoal;
    }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public boolean isSoundEffects() { return soundEffects; }
    public void setSoundEffects(boolean soundEffects) { this.soundEffects = soundEffects; }

    public boolean isReducedMotion() { return reducedMotion; }
    public void setReducedMotion(boolean reducedMotion) { this.reducedMotion = reducedMotion; }

    public boolean isNotifications() { return notifications; }
    public void setNotifications(boolean notifications) { this.notifications = notifications; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public LocalDate getChallengeStartDate() { return challengeStartDate; }
    public void setChallengeStartDate(LocalDate challengeStartDate) { this.challengeStartDate = challengeStartDate; }

    public int getDailyGoal() { return dailyGoal; }
    public void setDailyGoal(int dailyGoal) { this.dailyGoal = dailyGoal; }
}
