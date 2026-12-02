package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "xp_transactions")
public class XpTransaction {

    @Id
    @Column(length = 64)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Convert(converter = XpTransactionTypeConverter.class)
    @Column(nullable = false)
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.CHAR)
    private XpTransactionType type;

    @Column(nullable = false)
    private int amount;

    @Column(nullable = false)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(name = "challenge_day")
    private Integer challengeDay;

    @Column(name = "dedup_key", length = 100)
    private String dedupKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public XpTransaction() {}

    public XpTransaction(String id, User user, XpTransactionType type, int amount,
                         String description, Question question, Integer challengeDay,
                         String dedupKey) {
        this.id = id;
        this.user = user;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.question = question;
        this.challengeDay = challengeDay;
        this.dedupKey = dedupKey;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public XpTransactionType getType() { return type; }
    public void setType(XpTransactionType type) { this.type = type; }

    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }

    public Integer getChallengeDay() { return challengeDay; }
    public void setChallengeDay(Integer challengeDay) { this.challengeDay = challengeDay; }

    public String getDedupKey() { return dedupKey; }
    public void setDedupKey(String dedupKey) { this.dedupKey = dedupKey; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
