package com.questdsa.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;

public class UpdateChallengeSettingsRequest {

    private LocalDate challengeStartDate;

    @Min(value = 1, message = "Daily goal must be at least 1")
    @Max(value = 50, message = "Daily goal cannot exceed 50")
    private Integer dailyGoal;

    @jakarta.validation.constraints.AssertTrue(message = "Daily goal must be 4, 6, or 8 questions per day")
    public boolean isValidDailyGoal() {
        return dailyGoal == null || java.util.Set.of(4, 6, 8).contains(dailyGoal);
    }

    public UpdateChallengeSettingsRequest() {}

    public UpdateChallengeSettingsRequest(LocalDate challengeStartDate, Integer dailyGoal) {
        this.challengeStartDate = challengeStartDate;
        this.dailyGoal = dailyGoal;
    }

    public LocalDate getChallengeStartDate() { return challengeStartDate; }
    public void setChallengeStartDate(LocalDate challengeStartDate) { this.challengeStartDate = challengeStartDate; }

    public Integer getDailyGoal() { return dailyGoal; }
    public void setDailyGoal(Integer dailyGoal) { this.dailyGoal = dailyGoal; }
}
