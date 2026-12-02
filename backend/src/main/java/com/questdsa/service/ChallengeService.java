package com.questdsa.service;

import com.questdsa.dto.*;

import java.util.List;

public interface ChallengeService {
    ChallengeOverviewResponse getChallengeOverview(Long userId);
    List<ChallengeDayResponse> getAllChallengeDays(Long userId);
    ChallengeDayResponse getChallengeDay(Long userId, Integer dayNumber);
    TodayChallengeResponse getTodayChallenge(Long userId);
    ChallengeProgressResponse getChallengeProgress(Long userId);
    ChallengeSettingsResponse getChallengeSettings(Long userId);
    ChallengeSettingsResponse updateChallengeSettings(Long userId, UpdateChallengeSettingsRequest request);
}
