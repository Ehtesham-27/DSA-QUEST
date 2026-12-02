package com.questdsa.entity.battle;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "battle_submission_case_results", indexes = {
    @Index(name = "idx_bscr_submission", columnList = "submission_id")
})
public class BattleSubmissionCaseResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    private BattleSubmission submission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_case_id", nullable = false)
    private BattleTestCase testCase;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BattleVerdict verdict;

    @Column(name = "runtime_ms", nullable = false)
    private int runtimeMs = 0;

    @Column(name = "memory_kb", nullable = false)
    private int memoryKb = 0;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public BattleSubmissionCaseResult() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public BattleSubmission getSubmission() { return submission; }
    public void setSubmission(BattleSubmission submission) { this.submission = submission; }

    public BattleTestCase getTestCase() { return testCase; }
    public void setTestCase(BattleTestCase testCase) { this.testCase = testCase; }

    public BattleVerdict getVerdict() { return verdict; }
    public void setVerdict(BattleVerdict verdict) { this.verdict = verdict; }

    public int getRuntimeMs() { return runtimeMs; }
    public void setRuntimeMs(int runtimeMs) { this.runtimeMs = runtimeMs; }

    public int getMemoryKb() { return memoryKb; }
    public void setMemoryKb(int memoryKb) { this.memoryKb = memoryKb; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
