package com.questdsa.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "roadmap_revisions")
public class RoadmapRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "roadmap_id", nullable = false)
    private Roadmap roadmap;

    @Column(name = "previous_schedule_version", nullable = false)
    private int previousScheduleVersion;

    @Column(name = "new_schedule_version", nullable = false)
    private int newScheduleVersion;

    @Column(nullable = false, length = 255)
    private String reason;

    @Column(name = "old_target_end_date", nullable = false)
    private LocalDate oldTargetEndDate;

    @Column(name = "new_target_end_date", nullable = false)
    private LocalDate newTargetEndDate;

    @Column(name = "old_daily_workload")
    private Integer oldDailyWorkload;

    @Column(name = "new_daily_workload")
    private Integer newDailyWorkload;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public RoadmapRevision() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Roadmap getRoadmap() { return roadmap; }
    public void setRoadmap(Roadmap roadmap) { this.roadmap = roadmap; }

    public int getPreviousScheduleVersion() { return previousScheduleVersion; }
    public void setPreviousScheduleVersion(int previousScheduleVersion) { this.previousScheduleVersion = previousScheduleVersion; }

    public int getNewScheduleVersion() { return newScheduleVersion; }
    public void setNewScheduleVersion(int newScheduleVersion) { this.newScheduleVersion = newScheduleVersion; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDate getOldTargetEndDate() { return oldTargetEndDate; }
    public void setOldTargetEndDate(LocalDate oldTargetEndDate) { this.oldTargetEndDate = oldTargetEndDate; }

    public LocalDate getNewTargetEndDate() { return newTargetEndDate; }
    public void setNewTargetEndDate(LocalDate newTargetEndDate) { this.newTargetEndDate = newTargetEndDate; }

    public Integer getOldDailyWorkload() { return oldDailyWorkload; }
    public void setOldDailyWorkload(Integer oldDailyWorkload) { this.oldDailyWorkload = oldDailyWorkload; }

    public Integer getNewDailyWorkload() { return newDailyWorkload; }
    public void setNewDailyWorkload(Integer newDailyWorkload) { this.newDailyWorkload = newDailyWorkload; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
