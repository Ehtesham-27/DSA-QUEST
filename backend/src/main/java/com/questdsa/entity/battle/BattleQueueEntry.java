package com.questdsa.entity.battle;

import com.questdsa.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "battle_queue_entries", indexes = {
    @Index(name = "idx_bqe_status_lang", columnList = "status, language, difficulty"),
    @Index(name = "idx_bqe_user", columnList = "user_id")
})
public class BattleQueueEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 30)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BattleDifficulty difficulty;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds = 900;

    @Column(nullable = false)
    private int rating = 1200;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QueueStatus status = QueueStatus.QUEUED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "matched_battle_id")
    private Battle matchedBattle;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public BattleQueueEntry() {}

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public BattleDifficulty getDifficulty() { return difficulty; }
    public void setDifficulty(BattleDifficulty difficulty) { this.difficulty = difficulty; }

    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public QueueStatus getStatus() { return status; }
    public void setStatus(QueueStatus status) { this.status = status; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public Battle getMatchedBattle() { return matchedBattle; }
    public void setMatchedBattle(Battle matchedBattle) { this.matchedBattle = matchedBattle; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
