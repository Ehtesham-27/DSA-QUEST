package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "patterns")
public class Pattern {

    @Id
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(name = "pattern_name", nullable = false, length = 150)
    private String patternName;

    @Column(name = "recognition_clues", nullable = false, columnDefinition = "TEXT")
    private String recognitionClues;

    @Column(name = "core_idea", nullable = false, columnDefinition = "TEXT")
    private String coreIdea;

    @Column(name = "typical_complexity", nullable = false, length = 100)
    private String typicalComplexity;

    @Column(name = "problem_count", nullable = false)
    private int problemCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Pattern() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }

    public String getPatternName() { return patternName; }
    public void setPatternName(String patternName) { this.patternName = patternName; }

    public String getRecognitionClues() { return recognitionClues; }
    public void setRecognitionClues(String recognitionClues) { this.recognitionClues = recognitionClues; }

    public String getCoreIdea() { return coreIdea; }
    public void setCoreIdea(String coreIdea) { this.coreIdea = coreIdea; }

    public String getTypicalComplexity() { return typicalComplexity; }
    public void setTypicalComplexity(String typicalComplexity) { this.typicalComplexity = typicalComplexity; }

    public int getProblemCount() { return problemCount; }
    public void setProblemCount(int problemCount) { this.problemCount = problemCount; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
