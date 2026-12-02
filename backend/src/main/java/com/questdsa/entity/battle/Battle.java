package com.questdsa.entity.battle;

import com.questdsa.entity.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "battles", indexes = {
    @Index(name = "idx_b_status", columnList = "status"),
    @Index(name = "idx_b_created", columnList = "created_at")
})
public class Battle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "battle_code", nullable = false, unique = true, length = 36)
    private String battleCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BattleMode mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BattleVisibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BattleStatus status = BattleStatus.WAITING_FOR_OPPONENT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_version_id", nullable = false)
    private BattleProblemVersion problemVersion;

    @Column(nullable = false, length = 30)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BattleDifficulty difficulty;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds = 900;

    @Column(name = "start_time")
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id")
    private User winner;

    @Column(name = "is_draw", nullable = false)
    private boolean draw = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "battle", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<BattleParticipant> participants = new ArrayList<>();

    public Battle() {}

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBattleCode() { return battleCode; }
    public void setBattleCode(String battleCode) { this.battleCode = battleCode; }

    public BattleMode getMode() { return mode; }
    public void setMode(BattleMode mode) { this.mode = mode; }

    public BattleVisibility getVisibility() { return visibility; }
    public void setVisibility(BattleVisibility visibility) { this.visibility = visibility; }

    public BattleStatus getStatus() { return status; }
    public void setStatus(BattleStatus status) { this.status = status; }

    public BattleProblemVersion getProblemVersion() { return problemVersion; }
    public void setProblemVersion(BattleProblemVersion problemVersion) { this.problemVersion = problemVersion; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public BattleDifficulty getDifficulty() { return difficulty; }
    public void setDifficulty(BattleDifficulty difficulty) { this.difficulty = difficulty; }

    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }

    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }

    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }

    public User getWinner() { return winner; }
    public void setWinner(User winner) { this.winner = winner; }

    public boolean isDraw() { return draw; }
    public void setDraw(boolean draw) { this.draw = draw; }

    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public List<BattleParticipant> getParticipants() { return participants; }
    public void setParticipants(List<BattleParticipant> participants) { this.participants = participants; }
}
