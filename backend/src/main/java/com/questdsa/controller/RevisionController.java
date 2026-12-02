package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.CreateRevisionRequest;
import com.questdsa.dto.RevisionResponse;
import com.questdsa.dto.UpdateRevisionRequest;
import com.questdsa.entity.RevisionStatus;
import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.RevisionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/revisions")
public class RevisionController {

    private final RevisionService revisionService;
    private final UserRepository userRepository;

    public RevisionController(RevisionService revisionService, UserRepository userRepository) {
        this.revisionService = revisionService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RevisionResponse>>> getRevisions(
            @RequestParam(required = false) RevisionStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduledDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<RevisionResponse> list = revisionService.getRevisions(userId, status, scheduledDate);
        return ResponseEntity.ok(ApiResponse.success("Revision records fetched successfully", list));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<List<RevisionResponse>>> getTodayRevisions(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<RevisionResponse> list = revisionService.getTodayRevisions(userId);
        return ResponseEntity.ok(ApiResponse.success("Today's revisions fetched successfully", list));
    }

    @GetMapping("/upcoming")
    public ResponseEntity<ApiResponse<List<RevisionResponse>>> getUpcomingRevisions(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<RevisionResponse> list = revisionService.getUpcomingRevisions(userId);
        return ResponseEntity.ok(ApiResponse.success("Upcoming revisions fetched successfully", list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RevisionResponse>> getRevisionById(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RevisionResponse response = revisionService.getRevisionById(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Revision record fetched successfully", response));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RevisionResponse>> createRevision(
            @Valid @RequestBody CreateRevisionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RevisionResponse response = revisionService.createRevision(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Revision record created successfully", response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<RevisionResponse>> updateRevision(
            @PathVariable String id,
            @RequestBody UpdateRevisionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RevisionResponse response = revisionService.updateRevision(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Revision record updated successfully", response));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<RevisionResponse>> completeRevision(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        RevisionResponse response = revisionService.completeRevision(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Revision marked as completed successfully", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRevision(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        revisionService.deleteRevision(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Revision record deleted successfully", null));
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
