package com.questdsa.controller;

import com.questdsa.dto.*;
import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final UserRepository userRepository;

    public AnalyticsController(AnalyticsService analyticsService, UserRepository userRepository) {
        this.analyticsService = analyticsService;
        this.userRepository = userRepository;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<AnalyticsOverviewResponse>> getOverview(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        AnalyticsOverviewResponse response = analyticsService.getOverview(userId);
        return ResponseEntity.ok(ApiResponse.success("Analytics overview fetched successfully", response));
    }

    @GetMapping("/daily")
    public ResponseEntity<ApiResponse<List<DailyAnalyticsResponse>>> getDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<DailyAnalyticsResponse> response = analyticsService.getDailyAnalytics(userId, startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success("Daily analytics fetched successfully", response));
    }

    @GetMapping("/weekly")
    public ResponseEntity<ApiResponse<List<WeeklyAnalyticsResponse>>> getWeekly(
            @RequestParam(required = false, defaultValue = "12") Integer weeks,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<WeeklyAnalyticsResponse> response = analyticsService.getWeeklyAnalytics(userId, weeks);
        return ResponseEntity.ok(ApiResponse.success("Weekly analytics fetched successfully", response));
    }

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<List<MonthlyAnalyticsResponse>>> getMonthly(
            @RequestParam(required = false, defaultValue = "6") Integer months,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<MonthlyAnalyticsResponse> response = analyticsService.getMonthlyAnalytics(userId, months);
        return ResponseEntity.ok(ApiResponse.success("Monthly analytics fetched successfully", response));
    }

    @GetMapping("/difficulty")
    public ResponseEntity<ApiResponse<DifficultyAnalyticsResponse>> getDifficulty(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        DifficultyAnalyticsResponse response = analyticsService.getDifficultyAnalytics(userId);
        return ResponseEntity.ok(ApiResponse.success("Difficulty analytics fetched successfully", response));
    }

    @GetMapping("/topics")
    public ResponseEntity<ApiResponse<TopicAnalyticsResponse>> getTopics(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        TopicAnalyticsResponse response = analyticsService.getTopicAnalytics(userId);
        return ResponseEntity.ok(ApiResponse.success("Topic analytics fetched successfully", response));
    }

    @GetMapping("/focus")
    public ResponseEntity<ApiResponse<FocusAnalyticsResponse>> getFocus(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        FocusAnalyticsResponse response = analyticsService.getFocusAnalytics(userId);
        return ResponseEntity.ok(ApiResponse.success("Focus analytics fetched successfully", response));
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
