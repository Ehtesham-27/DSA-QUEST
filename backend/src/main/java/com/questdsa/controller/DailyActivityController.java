package com.questdsa.controller;

import com.questdsa.dto.ActivityLogResponse;
import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.DailyActivityResponse;
import com.questdsa.dto.DailyActivitySummaryResponse;
import com.questdsa.entity.ActivityType;
import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.DailyActivityService;
import com.questdsa.service.UserActivityLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/activity")
public class DailyActivityController {

    private final DailyActivityService dailyActivityService;
    private final UserActivityLogService userActivityLogService;
    private final UserRepository userRepository;

    public DailyActivityController(DailyActivityService dailyActivityService,
                                   UserActivityLogService userActivityLogService,
                                   UserRepository userRepository) {
        this.dailyActivityService = dailyActivityService;
        this.userActivityLogService = userActivityLogService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DailyActivityResponse>>> getUserActivity(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<DailyActivityResponse> list = dailyActivityService.getUserActivity(userId);
        return ResponseEntity.ok(ApiResponse.success("Daily activity records fetched successfully", list));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<DailyActivityResponse>> getTodayActivity(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        DailyActivityResponse response = dailyActivityService.getTodayActivity(userId);
        return ResponseEntity.ok(ApiResponse.success("Today's activity fetched successfully", response));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DailyActivitySummaryResponse>> getActivitySummary(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        DailyActivitySummaryResponse response = dailyActivityService.getActivitySummary(userId);
        return ResponseEntity.ok(ApiResponse.success("Daily activity summary fetched successfully", response));
    }

    @GetMapping("/log")
    public ResponseEntity<ApiResponse<Page<ActivityLogResponse>>> getActivityLog(
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ActivityType activityType = null;
        if (type != null && !type.trim().isEmpty()) {
            activityType = ActivityType.fromValue(type.trim());
        }

        Page<ActivityLogResponse> response = userActivityLogService.getActivityLog(
                userId, activityType, PageRequest.of(Math.max(0, page), Math.max(1, size)));
        return ResponseEntity.ok(ApiResponse.success("Activity log fetched successfully", response));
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
