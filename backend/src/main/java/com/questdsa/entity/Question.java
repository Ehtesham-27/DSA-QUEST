package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    private Integer id; // Preserves authentic 1 to 180 IDs

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(nullable = false, length = 100)
    private String section;

    @Column(nullable = false, length = 255)
    private String problem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Difficulty difficulty;

    @Column(nullable = false, length = 500)
    private String link;

    @Column(name = "key_idea", nullable = false, columnDefinition = "TEXT")
    private String keyIdea;

    @Column(name = "pattern_name", length = 150)
    private String patternName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public enum Difficulty {
        Easy, Medium, Hard
    }

    public Question() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getProblem() { return problem; }
    public void setProblem(String problem) { this.problem = problem; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    public String getKeyIdea() { return keyIdea; }
    public void setKeyIdea(String keyIdea) { this.keyIdea = keyIdea; }

    public String getPatternName() { return patternName; }
    public void setPatternName(String patternName) { this.patternName = patternName; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
