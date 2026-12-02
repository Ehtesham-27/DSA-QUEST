package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "topics")
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "step_order", nullable = false, unique = true)
    private int stepOrder;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "sections_summary", nullable = false, columnDefinition = "TEXT")
    private String sectionsSummary;

    @Column(name = "why_this_order", nullable = false, columnDefinition = "TEXT")
    private String whyThisOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "topic", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Question> questions = new ArrayList<>();

    public Topic() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public int getStepOrder() { return stepOrder; }
    public void setStepOrder(int stepOrder) { this.stepOrder = stepOrder; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSectionsSummary() { return sectionsSummary; }
    public void setSectionsSummary(String sectionsSummary) { this.sectionsSummary = sectionsSummary; }

    public String getWhyThisOrder() { return whyThisOrder; }
    public void setWhyThisOrder(String whyThisOrder) { this.whyThisOrder = whyThisOrder; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public List<Question> getQuestions() { return questions; }
    public void setQuestions(List<Question> questions) { this.questions = questions; }
}
