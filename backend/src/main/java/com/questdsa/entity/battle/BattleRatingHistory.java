package com.questdsa.entity.battle;

import com.questdsa.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "battle_rating_history", indexes = {
    @Index(name = "idx_brh_user", columnList = "user_id")
})
public class BattleRatingHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "battle_id", nullable = false)
    private Battle battle;

    @Column(name = "old_rating", nullable = false)
    private int oldRating;

    @Column(name = "new_rating", nullable = false)
    private int newRating;

    @Column(nullable = false)
    private int delta;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt = Instant.now();

    public BattleRatingHistory() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public Battle getBattle() { return battle; }
    public void setBattle(Battle battle) { this.battle = battle; }

    public int getOldRating() { return oldRating; }
    public void setOldRating(int oldRating) { this.oldRating = oldRating; }

    public int getNewRating() { return newRating; }
    public void setNewRating(int newRating) { this.newRating = newRating; }

    public int getDelta() { return delta; }
    public void setDelta(int delta) { this.delta = delta; }

    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
