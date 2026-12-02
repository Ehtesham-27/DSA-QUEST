package com.questdsa.controller;

import com.questdsa.dto.*;
import com.questdsa.entity.User;
import com.questdsa.entity.XpTransactionType;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.GamificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/gamification")
public class GamificationController {

    private final GamificationService gamificationService;
    private final UserRepository userRepository;

    public GamificationController(GamificationService gamificationService, UserRepository userRepository) {
        this.gamificationService = gamificationService;
        this.userRepository = userRepository;
    }

    // =========================================================================
    // PART 1 – XP ENDPOINTS
    // =========================================================================

    @GetMapping("/xp")
    public ResponseEntity<ApiResponse<XpResponse>> getXp(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        XpResponse response = gamificationService.getXp(userId);
        return ResponseEntity.ok(ApiResponse.success("XP details fetched successfully", response));
    }

    @GetMapping("/xp/history")
    public ResponseEntity<ApiResponse<Page<XpTransactionResponse>>> getXpHistory(
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        XpTransactionType txType = null;
        if (type != null && !type.trim().isEmpty()) {
            txType = XpTransactionType.fromValue(type.trim());
        }

        Page<XpTransactionResponse> response = gamificationService.getXpHistory(
                userId, txType, PageRequest.of(Math.max(0, page), Math.max(1, size)));
        return ResponseEntity.ok(ApiResponse.success("XP history fetched successfully", response));
    }

    @GetMapping("/xp/summary")
    public ResponseEntity<ApiResponse<XpSummaryResponse>> getXpSummary(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        XpSummaryResponse response = gamificationService.getXpSummary(userId);
        return ResponseEntity.ok(ApiResponse.success("XP summary fetched successfully", response));
    }

    // =========================================================================
    // PART 2 – ACHIEVEMENT ENDPOINTS
    // =========================================================================

    @GetMapping("/achievements")
    public ResponseEntity<ApiResponse<List<AchievementResponse>>> getAchievements(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<AchievementResponse> response = gamificationService.getAchievements(userId);
        return ResponseEntity.ok(ApiResponse.success("Achievements fetched successfully", response));
    }

    @GetMapping("/achievements/unlocked")
    public ResponseEntity<ApiResponse<List<AchievementResponse>>> getUnlockedAchievements(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<AchievementResponse> response = gamificationService.getUnlockedAchievements(userId);
        return ResponseEntity.ok(ApiResponse.success("Unlocked achievements fetched successfully", response));
    }

    @GetMapping("/achievements/locked")
    public ResponseEntity<ApiResponse<List<AchievementResponse>>> getLockedAchievements(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<AchievementResponse> response = gamificationService.getLockedAchievements(userId);
        return ResponseEntity.ok(ApiResponse.success("Locked achievements fetched successfully", response));
    }

    @GetMapping("/achievements/summary")
    public ResponseEntity<ApiResponse<AchievementSummaryResponse>> getAchievementSummary(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        AchievementSummaryResponse response = gamificationService.getAchievementSummary(userId);
        return ResponseEntity.ok(ApiResponse.success("Achievement summary fetched successfully", response));
    }

    // =========================================================================
    // PART 3 – STREAK ENDPOINTS
    // =========================================================================

    @GetMapping("/streak")
    public ResponseEntity<ApiResponse<StreakResponse>> getStreak(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        StreakResponse response = gamificationService.getStreak(userId);
        return ResponseEntity.ok(ApiResponse.success("Streak details fetched successfully", response));
    }

    @GetMapping("/streak/history")
    public ResponseEntity<ApiResponse<List<StreakHistoryItemResponse>>> getStreakHistory(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<StreakHistoryItemResponse> response = gamificationService.getStreakHistory(userId);
        return ResponseEntity.ok(ApiResponse.success("Streak history fetched successfully", response));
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
