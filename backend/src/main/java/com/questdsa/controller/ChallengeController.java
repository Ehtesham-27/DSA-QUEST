package com.questdsa.controller;

import com.questdsa.dto.*;
import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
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
    private final UserRepository userRepository;

    public ChallengeController(ChallengeService challengeService, UserRepository userRepository) {
        this.challengeService = challengeService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ChallengeOverviewResponse>> getChallengeOverview(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ChallengeOverviewResponse response = challengeService.getChallengeOverview(userId);
        return ResponseEntity.ok(ApiResponse.success("Challenge overview fetched successfully", response));
    }

    @GetMapping("/days")
    public ResponseEntity<ApiResponse<List<ChallengeDayResponse>>> getAllChallengeDays(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<ChallengeDayResponse> days = challengeService.getAllChallengeDays(userId);
        return ResponseEntity.ok(ApiResponse.success("All challenge days fetched successfully", days));
    }

    @GetMapping("/days/{dayNumber}")
    public ResponseEntity<ApiResponse<ChallengeDayResponse>> getChallengeDay(
            @PathVariable Integer dayNumber,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ChallengeDayResponse response = challengeService.getChallengeDay(userId, dayNumber);
        return ResponseEntity.ok(ApiResponse.success("Challenge day details fetched successfully", response));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<TodayChallengeResponse>> getTodayChallenge(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        TodayChallengeResponse response = challengeService.getTodayChallenge(userId);
        return ResponseEntity.ok(ApiResponse.success("Today's challenge fetched successfully", response));
    }

    @GetMapping("/progress")
    public ResponseEntity<ApiResponse<ChallengeProgressResponse>> getChallengeProgress(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ChallengeProgressResponse response = challengeService.getChallengeProgress(userId);
        return ResponseEntity.ok(ApiResponse.success("Challenge progress fetched successfully", response));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<ChallengeSettingsResponse>> getChallengeSettings(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ChallengeSettingsResponse response = challengeService.getChallengeSettings(userId);
        return ResponseEntity.ok(ApiResponse.success("Challenge settings fetched successfully", response));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<ChallengeSettingsResponse>> updateChallengeSettings(
            @Valid @RequestBody UpdateChallengeSettingsRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ChallengeSettingsResponse response = challengeService.updateChallengeSettings(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Challenge settings updated successfully", response));
    }

    private Long resolveUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails cud) {
            return cud.getId();
        }
        return userRepository.findByUsername(userDetails.getUsername())
                .map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userDetails.getUsername()));
    }
}
