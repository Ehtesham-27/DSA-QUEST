package com.questdsa.entity.battle;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "battle_problem_versions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"problem_id", "version"})
})
public class BattleProblemVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_id", nullable = false)
    private BattleProblem problem;

    @Column(nullable = false)
    private int version = 1;

    @Column(name = "time_limit_ms", nullable = false)
    private int timeLimitMs = 2000;

    @Column(name = "memory_limit_mb", nullable = false)
    private int memoryLimitMb = 256;

    @Column(name = "starter_code_json", nullable = false, columnDefinition = "JSON")
    private String starterCodeJson;

    @Column(name = "harness_code_json", nullable = false, columnDefinition = "JSON")
    private String harnessCodeJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("testOrder ASC")
    private List<BattleTestCase> testCases = new ArrayList<>();

    public BattleProblemVersion() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public BattleProblem getProblem() { return problem; }
    public void setProblem(BattleProblem problem) { this.problem = problem; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public int getTimeLimitMs() { return timeLimitMs; }
    public void setTimeLimitMs(int timeLimitMs) { this.timeLimitMs = timeLimitMs; }

    public int getMemoryLimitMb() { return memoryLimitMb; }
    public void setMemoryLimitMb(int memoryLimitMb) { this.memoryLimitMb = memoryLimitMb; }

    public String getStarterCodeJson() { return starterCodeJson; }
    public void setStarterCodeJson(String starterCodeJson) { this.starterCodeJson = starterCodeJson; }

    public String getHarnessCodeJson() { return harnessCodeJson; }
    public void setHarnessCodeJson(String harnessCodeJson) { this.harnessCodeJson = harnessCodeJson; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public List<BattleTestCase> getTestCases() { return testCases; }
    public void setTestCases(List<BattleTestCase> testCases) { this.testCases = testCases; }
}
