package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "user_question_progress", uniqueConstraints = {
    @UniqueConstraint(name = "uk_uqp_user_question", columnNames = {"user_id", "question_id"})
}, indexes = {
    @Index(name = "idx_uqp_user_status", columnList = "user_id, status"),
    @Index(name = "idx_uqp_user_revision", columnList = "user_id, marked_for_revision")
})
public class UserQuestionProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false)
    private int attempts = 0;

    @Column(name = "time_spent_seconds", nullable = false)
    private int timeSpentSeconds = 0;

    @Column(nullable = false)
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.CHAR)
    private ProgressStatus status = ProgressStatus.NOT_STARTED;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "date_solved")
    private LocalDate dateSolved;

    @Column(name = "marked_for_revision", nullable = false)
    private boolean markedForRevision = false;

    @Column(name = "marked_for_reattempt", nullable = false)
    private boolean markedForReattempt = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public UserQuestionProgress() {}

    public UserQuestionProgress(User user, Question question) {
        this.user = user;
        this.question = question;
        this.status = ProgressStatus.NOT_STARTED;
        this.attempts = 0;
        this.timeSpentSeconds = 0;
        this.markedForRevision = false;
        this.markedForReattempt = false;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }

    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }

    public int getTimeSpentSeconds() { return timeSpentSeconds; }
    public void setTimeSpentSeconds(int timeSpentSeconds) { this.timeSpentSeconds = timeSpentSeconds; }

    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDate getDateSolved() { return dateSolved; }
    public void setDateSolved(LocalDate dateSolved) { this.dateSolved = dateSolved; }

    public boolean isMarkedForRevision() { return markedForRevision; }
    public void setMarkedForRevision(boolean markedForRevision) { this.markedForRevision = markedForRevision; }

    public boolean isMarkedForReattempt() { return markedForReattempt; }
    public void setMarkedForReattempt(boolean markedForReattempt) { this.markedForReattempt = markedForReattempt; }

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
