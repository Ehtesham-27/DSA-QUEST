package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.FocusSessionResponse;
import com.questdsa.dto.FocusSummaryResponse;
import com.questdsa.dto.StartFocusSessionRequest;
import com.questdsa.security.CustomUserDetailsService;
import com.questdsa.service.FocusService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/focus")
public class FocusController {

    private final FocusService focusService;
    private final CustomUserDetailsService principals;

    public FocusController(FocusService focusService, CustomUserDetailsService principals) {
        this.focusService = focusService;
        this.principals = principals;
    }

    @PostMapping("/start")
    public ResponseEntity<ApiResponse<FocusSessionResponse>> startFocusSession(
            @RequestBody(required = false) StartFocusSessionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        FocusSessionResponse response = focusService.startFocusSession(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Focus session started successfully", response));
    }

    @PostMapping("/{id}/finish")
    public ResponseEntity<ApiResponse<FocusSessionResponse>> finishFocusSession(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        FocusSessionResponse response = focusService.finishFocusSession(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Focus session finished successfully", response));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<FocusSessionResponse>>> getFocusSessions(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        List<FocusSessionResponse> list = focusService.getFocusSessions(userId);
        return ResponseEntity.ok(ApiResponse.success("Focus sessions fetched successfully", list));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<FocusSessionResponse>> getActiveSession(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        FocusSessionResponse response = focusService.getActiveSession(userId);
        String message = response != null ? "Active focus session fetched successfully" : "No active focus session";
        return ResponseEntity.ok(ApiResponse.success(message, response));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<FocusSummaryResponse>> getFocusSummary(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = principals.resolveUserId(userDetails);
        FocusSummaryResponse response = focusService.getFocusSummary(userId);
        return ResponseEntity.ok(ApiResponse.success("Focus summary fetched successfully", response));
    }
}
