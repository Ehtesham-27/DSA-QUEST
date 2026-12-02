package com.questdsa.controller;

import com.questdsa.dto.*;
import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.RoadmapService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roadmap")
public class RoadmapController {

    private final RoadmapService roadmapService;
    private final UserRepository userRepository;

    public RoadmapController(RoadmapService roadmapService, UserRepository userRepository) {
        this.roadmapService = roadmapService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RoadmapOverviewResponse>> createRoadmap(
            @Valid @RequestBody CreateRoadmapRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapOverviewResponse response = roadmapService.createRoadmap(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Roadmap created successfully", response));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<RoadmapOverviewResponse>> getActiveRoadmap(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapOverviewResponse response = roadmapService.getActiveRoadmap(userId);
        return ResponseEntity.ok(ApiResponse.success("Active roadmap fetched successfully", response));
    }

    @PostMapping("/preview")
    public ResponseEntity<ApiResponse<RoadmapPreviewResponse>> previewSchedule(
            @RequestBody CreateRoadmapRequest request) {
        RoadmapPreviewResponse preview = roadmapService.previewSchedule(request);
        return ResponseEntity.ok(ApiResponse.success("Roadmap preview generated successfully", preview));
    }

    @GetMapping("/{id}/days")
    public ResponseEntity<ApiResponse<List<RoadmapDayResponse>>> getRoadmapDays(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<RoadmapDayResponse> days = roadmapService.getRoadmapDays(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Roadmap days fetched successfully", days));
    }

    @GetMapping("/{id}/days/{dayNumber}")
    public ResponseEntity<ApiResponse<RoadmapDayResponse>> getRoadmapDay(
            @PathVariable Long id,
            @PathVariable int dayNumber,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapDayResponse day = roadmapService.getRoadmapDay(userId, id, dayNumber);
        return ResponseEntity.ok(ApiResponse.success("Roadmap day fetched successfully", day));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<RoadmapDayResponse>> getTodayRoadmap(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapDayResponse response = roadmapService.getTodayRoadmap(userId);
        return ResponseEntity.ok(ApiResponse.success("Today's roadmap tasks fetched successfully", response));
    }

    @GetMapping("/{id}/replan-proposal")
    public ResponseEntity<ApiResponse<ReplanProposalResponse>> getReplanProposal(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ReplanProposalResponse proposal = roadmapService.getReplanProposal(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Replan proposal generated successfully", proposal));
    }

    @PostMapping("/{id}/replan-accept")
    public ResponseEntity<ApiResponse<RoadmapOverviewResponse>> acceptReplan(
            @PathVariable Long id,
            @Valid @RequestBody AcceptReplanRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapOverviewResponse response = roadmapService.acceptReplan(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Schedule replan accepted and applied successfully", response));
    }

    @PostMapping("/{id}/include-new")
    public ResponseEntity<ApiResponse<RoadmapOverviewResponse>> includeNewQuestions(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapOverviewResponse response = roadmapService.includeNewCatalogQuestions(userId, id);
        return ResponseEntity.ok(ApiResponse.success("New catalog questions included successfully", response));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<ApiResponse<RoadmapOverviewResponse>> pauseRoadmap(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapOverviewResponse response = roadmapService.pauseRoadmap(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Roadmap paused successfully", response));
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<ApiResponse<RoadmapOverviewResponse>> resumeRoadmap(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RoadmapOverviewResponse response = roadmapService.resumeRoadmap(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Roadmap resumed successfully", response));
    }

    private Long resolveUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails cud) {
            return cud.getId();
        }
        return userRepository.findByUsernameOrEmail(userDetails.getUsername(), userDetails.getUsername())
                .map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
