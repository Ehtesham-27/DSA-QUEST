package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "daily_activity", uniqueConstraints = {
    @UniqueConstraint(name = "uk_da_user_date", columnNames = {"user_id", "activity_date"})
}, indexes = {
    @Index(name = "idx_da_user_date", columnList = "user_id, activity_date")
})
public class DailyActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "activity_date", nullable = false)
    private LocalDate activityDate;

    @Column(name = "questions_completed", nullable = false)
    private int questionsCompleted = 0;

    @Column(name = "xp_earned", nullable = false)
    private int xpEarned = 0;

    @Column(name = "streak_maintained", nullable = false)
    private boolean streakMaintained = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public DailyActivity() {}

    public DailyActivity(User user, LocalDate activityDate) {
        this.user = user;
        this.activityDate = activityDate;
        this.questionsCompleted = 0;
        this.xpEarned = 0;
        this.streakMaintained = true;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public LocalDate getActivityDate() { return activityDate; }
    public void setActivityDate(LocalDate activityDate) { this.activityDate = activityDate; }

    public int getQuestionsCompleted() { return questionsCompleted; }
    public void setQuestionsCompleted(int questionsCompleted) { this.questionsCompleted = questionsCompleted; }

    public int getXpEarned() { return xpEarned; }
    public void setXpEarned(int xpEarned) { this.xpEarned = xpEarned; }

    public boolean isStreakMaintained() { return streakMaintained; }
    public void setStreakMaintained(boolean streakMaintained) { this.streakMaintained = streakMaintained; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
