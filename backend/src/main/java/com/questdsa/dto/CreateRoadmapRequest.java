package com.questdsa.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public class CreateRoadmapRequest {

    @NotBlank(message = "Roadmap name is required")
    private String name = "My DSA Mastery Roadmap";

    @NotNull(message = "Duration in days is required")
    @Min(value = 1, message = "Duration must be at least 1 day")
    @Max(value = 365, message = "Duration cannot exceed 365 days")
    private Integer durationDays; // 15, 30, 45, 60, 90, or custom

    private LocalDate startDate;

    private String timezone;

    private List<Integer> selectedQuestionIds; // optional subset; if empty, uses full eligible catalog

    public CreateRoadmapRequest() {}

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public List<Integer> getSelectedQuestionIds() { return selectedQuestionIds; }
    public void setSelectedQuestionIds(List<Integer> selectedQuestionIds) { this.selectedQuestionIds = selectedQuestionIds; }
}
