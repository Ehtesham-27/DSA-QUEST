package com.questdsa.dto;

public class TodayChallengeResponse {

    private boolean challengeStarted;
    private Integer currentDayNumber;
    private ChallengeDayResponse day;
    private String message;

    public TodayChallengeResponse() {}

    public TodayChallengeResponse(boolean challengeStarted, Integer currentDayNumber, ChallengeDayResponse day, String message) {
        this.challengeStarted = challengeStarted;
        this.currentDayNumber = currentDayNumber;
        this.day = day;
        this.message = message;
    }

    public boolean isChallengeStarted() { return challengeStarted; }
    public void setChallengeStarted(boolean challengeStarted) { this.challengeStarted = challengeStarted; }

    public Integer getCurrentDayNumber() { return currentDayNumber; }
    public void setCurrentDayNumber(Integer currentDayNumber) { this.currentDayNumber = currentDayNumber; }

    public ChallengeDayResponse getDay() { return day; }
    public void setDay(ChallengeDayResponse day) { this.day = day; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
