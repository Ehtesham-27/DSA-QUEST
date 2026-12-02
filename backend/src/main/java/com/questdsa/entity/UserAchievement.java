package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "user_achievements")
public class UserAchievement {

    @EmbeddedId
    private UserAchievementId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("achievementId")
    @JoinColumn(name = "achievement_id", nullable = false)
    private Achievement achievement;

    @Column(name = "unlocked_at", nullable = false)
    private Instant unlockedAt = Instant.now();

    public UserAchievement() {}

    public UserAchievement(User user, Achievement achievement) {
        this.id = new UserAchievementId(user.getId(), achievement.getId());
        this.user = user;
        this.achievement = achievement;
        this.unlockedAt = Instant.now();
    }

    public UserAchievement(User user, Achievement achievement, Instant unlockedAt) {
        this.id = new UserAchievementId(user.getId(), achievement.getId());
        this.user = user;
        this.achievement = achievement;
        this.unlockedAt = unlockedAt != null ? unlockedAt : Instant.now();
    }

    public UserAchievementId getId() { return id; }
    public void setId(UserAchievementId id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Achievement getAchievement() { return achievement; }
    public void setAchievement(Achievement achievement) { this.achievement = achievement; }

    public Instant getUnlockedAt() { return unlockedAt; }
    public void setUnlockedAt(Instant unlockedAt) { this.unlockedAt = unlockedAt; }
}
