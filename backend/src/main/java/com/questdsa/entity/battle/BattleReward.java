package com.questdsa.entity.battle;

import com.questdsa.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "battle_rewards", uniqueConstraints = {
    @UniqueConstraint(name = "uk_br_idempotency", columnNames = {"idempotency_key"})
})
public class BattleReward {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "battle_id", nullable = false)
    private Battle battle;

    @Column(name = "xp_amount", nullable = false)
    private int xpAmount;

    @Column(name = "reward_type", nullable = false, length = 50)
    private String rewardType;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "awarded_at", nullable = false, updatable = false)
    private Instant awardedAt = Instant.now();

    public BattleReward() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public Battle getBattle() { return battle; }
    public void setBattle(Battle battle) { this.battle = battle; }

    public int getXpAmount() { return xpAmount; }
    public void setXpAmount(int xpAmount) { this.xpAmount = xpAmount; }

    public String getRewardType() { return rewardType; }
    public void setRewardType(String rewardType) { this.rewardType = rewardType; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public Instant getAwardedAt() { return awardedAt; }
    public void setAwardedAt(Instant awardedAt) { this.awardedAt = awardedAt; }
}
