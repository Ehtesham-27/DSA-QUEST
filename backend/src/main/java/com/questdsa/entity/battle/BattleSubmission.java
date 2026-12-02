package com.questdsa.entity.battle;

import com.questdsa.entity.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "battle_submissions", indexes = {
    @Index(name = "idx_bs_battle_user", columnList = "battle_id, user_id")
})
public class BattleSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "battle_id", nullable = false)
    private Battle battle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 30)
    private String language;

    @Column(name = "source_code", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String sourceCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus status = SubmissionStatus.QUEUED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BattleVerdict verdict = BattleVerdict.QUEUED;

    @Column(name = "runtime_ms", nullable = false)
    private int runtimeMs = 0;

    @Column(name = "memory_kb", nullable = false)
    private int memoryKb = 0;

    @Column(name = "passed_test_cases", nullable = false)
    private int passedTestCases = 0;

    @Column(name = "total_test_cases", nullable = false)
    private int totalTestCases = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "provider_token", length = 100)
    private String providerToken;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "judged_at")
    private Instant judgedAt;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<BattleSubmissionCaseResult> caseResults = new ArrayList<>();

    public BattleSubmission() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public Battle getBattle() { return battle; }
    public void setBattle(Battle battle) { this.battle = battle; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }

    public SubmissionStatus getStatus() { return status; }
    public void setStatus(SubmissionStatus status) { this.status = status; }

    public BattleVerdict getVerdict() { return verdict; }
    public void setVerdict(BattleVerdict verdict) { this.verdict = verdict; }

    public int getRuntimeMs() { return runtimeMs; }
    public void setRuntimeMs(int runtimeMs) { this.runtimeMs = runtimeMs; }

    public int getMemoryKb() { return memoryKb; }
    public void setMemoryKb(int memoryKb) { this.memoryKb = memoryKb; }

    public int getPassedTestCases() { return passedTestCases; }
    public void setPassedTestCases(int passedTestCases) { this.passedTestCases = passedTestCases; }

    public int getTotalTestCases() { return totalTestCases; }
    public void setTotalTestCases(int totalTestCases) { this.totalTestCases = totalTestCases; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getProviderToken() { return providerToken; }
    public void setProviderToken(String providerToken) { this.providerToken = providerToken; }

    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }

    public Instant getJudgedAt() { return judgedAt; }
    public void setJudgedAt(Instant judgedAt) { this.judgedAt = judgedAt; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public List<BattleSubmissionCaseResult> getCaseResults() { return caseResults; }
    public void setCaseResults(List<BattleSubmissionCaseResult> caseResults) { this.caseResults = caseResults; }
}
