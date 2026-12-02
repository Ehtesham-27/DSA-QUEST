package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "user_settings")
public class UserSettings {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Theme theme = Theme.light;

    @Column(name = "sound_effects", nullable = false)
    private boolean soundEffects = true;

    @Column(name = "reduced_motion", nullable = false)
    private boolean reducedMotion = false;

    @Column(nullable = false)
    private boolean notifications = true;

    @Column(nullable = false, length = 50)
    private String timezone = "UTC";

    @Column(name = "challenge_start_date")
    private LocalDate challengeStartDate;

    @Column(name = "daily_goal", nullable = false)
    private int dailyGoal = 6;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public enum Theme {
        light, dark
    }

    public UserSettings() {}

    public UserSettings(User user) {
        this.user = user;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Theme getTheme() { return theme; }
    public void setTheme(Theme theme) { this.theme = theme; }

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

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
