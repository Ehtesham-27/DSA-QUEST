package com.questdsa.controller;

import com.questdsa.dto.*;
import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.QuestionProgressService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/progress")
public class QuestionProgressController {

    private final QuestionProgressService progressService;
    private final UserRepository userRepository;

    public QuestionProgressController(QuestionProgressService progressService, UserRepository userRepository) {
        this.progressService = progressService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<QuestionProgressResponse>>> getUserProgress(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<QuestionProgressResponse> progressList = progressService.getUserProgress(userId);
        return ResponseEntity.ok(ApiResponse.success("User progress fetched successfully", progressList));
    }

    @GetMapping("/{questionId}")
    public ResponseEntity<ApiResponse<QuestionProgressResponse>> getQuestionProgress(
            @PathVariable Integer questionId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        QuestionProgressResponse response = progressService.getQuestionProgress(userId, questionId);
        return ResponseEntity.ok(ApiResponse.success("Question progress fetched successfully", response));
    }

    @PutMapping("/{questionId}")
    public ResponseEntity<ApiResponse<QuestionProgressResponse>> updateProgress(
            @PathVariable Integer questionId,
            @Valid @RequestBody UpdateQuestionProgressRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        QuestionProgressResponse response = progressService.updateProgress(userId, questionId, request);
        return ResponseEntity.ok(ApiResponse.success("Question progress updated successfully", response));
    }

    @PatchMapping("/{questionId}/status")
    public ResponseEntity<ApiResponse<QuestionProgressResponse>> updateStatus(
            @PathVariable Integer questionId,
            @Valid @RequestBody UpdateQuestionStatusRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        QuestionProgressResponse response = progressService.updateStatus(userId, questionId, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success("Question status updated successfully", response));
    }

    @PatchMapping("/{questionId}/notes")
    public ResponseEntity<ApiResponse<QuestionProgressResponse>> updateNotes(
            @PathVariable Integer questionId,
            @RequestBody UpdateNotesRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        String notes = request != null ? request.getNotes() : null;
        QuestionProgressResponse response = progressService.updateNotes(userId, questionId, notes);
        return ResponseEntity.ok(ApiResponse.success("Question notes updated successfully", response));
    }

    @PatchMapping("/{questionId}/revision")
    public ResponseEntity<ApiResponse<QuestionProgressResponse>> toggleRevision(
            @PathVariable Integer questionId,
            @RequestBody(required = false) ToggleFlagRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        Boolean explicitFlag = request != null ? request.getFlag() : null;
        QuestionProgressResponse response = progressService.toggleRevision(userId, questionId, explicitFlag);
        return ResponseEntity.ok(ApiResponse.success("Revision flag updated successfully", response));
    }

    @PatchMapping("/{questionId}/reattempt")
    public ResponseEntity<ApiResponse<QuestionProgressResponse>> toggleReattempt(
            @PathVariable Integer questionId,
            @RequestBody(required = false) ToggleFlagRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        Boolean explicitFlag = request != null ? request.getFlag() : null;
        QuestionProgressResponse response = progressService.toggleReattempt(userId, questionId, explicitFlag);
        return ResponseEntity.ok(ApiResponse.success("Reattempt flag updated successfully", response));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<ProgressSummaryResponse>> getProgressSummary(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        ProgressSummaryResponse summary = progressService.getProgressSummary(userId);
        return ResponseEntity.ok(ApiResponse.success("Progress summary calculated successfully", summary));
    }

    private Long resolveUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getId();
        }
        return userRepository.findByUsername(userDetails.getUsername())
                .map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userDetails.getUsername()));
    }
}
