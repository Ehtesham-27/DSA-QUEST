package com.questdsa.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RoadmapDayResponse {
    private Long id;
    private int dayNumber;
    private LocalDate scheduledDate;
    private int plannedQuestionCount;
    private int completedQuestionCount;
    private String status; // locked, upcoming, active, completed, missed
    private List<RoadmapTaskResponse> tasks = new ArrayList<>();

    public RoadmapDayResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public int getPlannedQuestionCount() { return plannedQuestionCount; }
    public void setPlannedQuestionCount(int plannedQuestionCount) { this.plannedQuestionCount = plannedQuestionCount; }

    public int getCompletedQuestionCount() { return completedQuestionCount; }
    public void setCompletedQuestionCount(int completedQuestionCount) { this.completedQuestionCount = completedQuestionCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<RoadmapTaskResponse> getTasks() { return tasks; }
    public void setTasks(List<RoadmapTaskResponse> tasks) { this.tasks = tasks; }
}
