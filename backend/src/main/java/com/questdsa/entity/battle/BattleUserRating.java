package com.questdsa.entity.battle;

import com.questdsa.entity.User;
import jakarta.persistence.*;
import org.springframework.data.domain.Persistable;
import java.time.Instant;

@Entity
@Table(name = "battle_user_ratings", indexes = {
    @Index(name = "idx_bur_rating", columnList = "rating DESC")
})
public class BattleUserRating implements Persistable<Long> {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Transient
    private boolean isNew = true;

    @Column(nullable = false)
    private int rating = 1200;

    @Column(nullable = false)
    private int wins = 0;

    @Column(nullable = false)
    private int losses = 0;

    @Column(nullable = false)
    private int draws = 0;

    @Column(name = "peak_rating", nullable = false)
    private int peakRating = 1200;

    @Column(name = "win_streak", nullable = false)
    private int winStreak = 0;

    @Column(name = "highest_win_streak", nullable = false)
    private int highestWinStreak = 0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public BattleUserRating() {}

    public BattleUserRating(User user) {
        this.user = user;
        if (user != null && user.getId() != null) {
            this.userId = user.getId();
        }
    }

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public int getWins() { return wins; }
    public void setWins(int wins) { this.wins = wins; }

    public int getLosses() { return losses; }
    public void setLosses(int losses) { this.losses = losses; }

    public int getDraws() { return draws; }
    public void setDraws(int draws) { this.draws = draws; }

    public int getPeakRating() { return peakRating; }
    public void setPeakRating(int peakRating) { this.peakRating = peakRating; }

    public int getWinStreak() { return winStreak; }
    public void setWinStreak(int winStreak) { this.winStreak = winStreak; }

    public int getHighestWinStreak() { return highestWinStreak; }
    public void setHighestWinStreak(int highestWinStreak) { this.highestWinStreak = highestWinStreak; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
