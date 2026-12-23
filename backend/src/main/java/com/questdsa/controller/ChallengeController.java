package com.questdsa.controller;

import com.questdsa.dto.*;
import com.questdsa.security.CustomUserDetailsService;
import com.questdsa.service.ChallengeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/challenge")
public class ChallengeController {

    private final ChallengeService challengeService;
    private final CustomUserDetailsService principals;

    public ChallengeController(ChallengeService challengeService, CustomUserDetailsService principals) {
        this.challengeService = challengeService;
        this.principals = principals;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ChallengeOverviewResponse>> getChallengeOverview(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        ChallengeOverviewResponse response = challengeService.getChallengeOverview(userId);
        return ResponseEntity.ok(ApiResponse.success("Challenge overview fetched successfully", response));
    }

    @GetMapping("/days")
    public ResponseEntity<ApiResponse<List<ChallengeDayResponse>>> getAllChallengeDays(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        List<ChallengeDayResponse> days = challengeService.getAllChallengeDays(userId);
        return ResponseEntity.ok(ApiResponse.success("All challenge days fetched successfully", days));
    }

    @GetMapping("/days/{dayNumber}")
    public ResponseEntity<ApiResponse<ChallengeDayResponse>> getChallengeDay(
            @PathVariable Integer dayNumber,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        ChallengeDayResponse response = challengeService.getChallengeDay(userId, dayNumber);
        return ResponseEntity.ok(ApiResponse.success("Challenge day details fetched successfully", response));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<TodayChallengeResponse>> getTodayChallenge(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        TodayChallengeResponse response = challengeService.getTodayChallenge(userId);
        return ResponseEntity.ok(ApiResponse.success("Today's challenge fetched successfully", response));
    }

    @GetMapping("/progress")
    public ResponseEntity<ApiResponse<ChallengeProgressResponse>> getChallengeProgress(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        ChallengeProgressResponse response = challengeService.getChallengeProgress(userId);
        return ResponseEntity.ok(ApiResponse.success("Challenge progress fetched successfully", response));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<ChallengeSettingsResponse>> getChallengeSettings(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        ChallengeSettingsResponse response = challengeService.getChallengeSettings(userId);
        return ResponseEntity.ok(ApiResponse.success("Challenge settings fetched successfully", response));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<ChallengeSettingsResponse>> updateChallengeSettings(
            @Valid @RequestBody UpdateChallengeSettingsRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        ChallengeSettingsResponse response = challengeService.updateChallengeSettings(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Challenge settings updated successfully", response));
    }
}
