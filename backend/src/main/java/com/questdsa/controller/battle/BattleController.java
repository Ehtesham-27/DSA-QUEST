package com.questdsa.controller.battle;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.battle.*;
import com.questdsa.entity.User;
import com.questdsa.entity.battle.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.battle.BattleInvitationService;
import com.questdsa.service.battle.BattleService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/battles")
public class BattleController {

    private final BattleService battleService;
    private final BattleInvitationService invitationService;
    private final UserRepository userRepository;

    @Autowired
    public BattleController(
            BattleService battleService,
            BattleInvitationService invitationService,
            UserRepository userRepository) {
        this.battleService = battleService;
        this.invitationService = invitationService;
        this.userRepository = userRepository;
    }

    private Long resolveUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails cud) {
            return cud.getId();
        }
        return userRepository.findByUsername(userDetails.getUsername())
                .map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userDetails.getUsername()));
    }

    // =========================================================================
    // PROBLEMS
    // =========================================================================

    @GetMapping("/problems")
    public ResponseEntity<ApiResponse<List<BattleProblem>>> getProblems() {
        List<BattleProblem> problems = battleService.getAvailableProblems();
        return ResponseEntity.ok(ApiResponse.success("Available battle problems fetched successfully", problems));
    }

    @GetMapping("/problems/{id}")
    public ResponseEntity<ApiResponse<BattleProblem>> getProblem(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        BattleProblem problem = battleService.getBattleProblem(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Battle problem fetched successfully", problem));
    }

    // =========================================================================
    // FRIEND INVITATIONS
    // =========================================================================

    @PostMapping("/invitations")
    public ResponseEntity<ApiResponse<BattleResponse>> createInvitation(
            @Valid @RequestBody BattleCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        int duration = request.durationSeconds() > 0 ? request.durationSeconds() : 900;
        Battle battle = battleService.createFriendBattle(
                userId,
                request.inviteeUsername(),
                request.difficulty(),
                request.language(),
                duration,
                request.problemId()
        );
        List<BattleTestCase> testCases = battleService.getPublicTestCases(battle.getProblemVersion().getId());
        return ResponseEntity.ok(ApiResponse.success("Battle invitation created successfully", BattleResponse.fromEntity(battle, testCases)));
    }

    @GetMapping("/invitations/incoming")
    public ResponseEntity<ApiResponse<List<BattleInvitationResponse>>> getIncomingInvitations(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<BattleInvitationResponse> invitations = invitationService.getIncomingInvitations(userId)
                .stream().map(BattleInvitationResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success("Incoming invitations fetched successfully", invitations));
    }

    @GetMapping("/invitations/outgoing")
    public ResponseEntity<ApiResponse<List<BattleInvitationResponse>>> getOutgoingInvitations(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<BattleInvitationResponse> invitations = invitationService.getOutgoingInvitations(userId)
                .stream().map(BattleInvitationResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success("Outgoing invitations fetched successfully", invitations));
    }

    @PostMapping("/invitations/{id}/accept")
    public ResponseEntity<ApiResponse<BattleResponse>> acceptInvitation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        Battle battle = invitationService.acceptInvitation(id, userId);
        Battle fullBattle = battleService.getBattle(battle.getId(), userId);
        List<BattleTestCase> testCases = battleService.getPublicTestCases(fullBattle.getProblemVersion().getId());
        return ResponseEntity.ok(ApiResponse.success("Battle invitation accepted successfully", BattleResponse.fromEntity(fullBattle, testCases)));
    }

    @PostMapping("/invitations/{id}/decline")
    public ResponseEntity<ApiResponse<Void>> declineInvitation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        invitationService.declineInvitation(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Battle invitation declined successfully", null));
    }

    @PostMapping("/invitations/{id}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancelInvitation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        invitationService.cancelInvitation(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Battle invitation cancelled successfully", null));
    }

    // =========================================================================
    // BATTLE WORKSPACE & LIFECYCLE
    // =========================================================================

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BattleResponse>> getBattle(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        Battle battle = battleService.getBattle(id, userId);
        List<BattleTestCase> testCases = battleService.getPublicTestCases(battle.getProblemVersion().getId());
        return ResponseEntity.ok(ApiResponse.success("Battle fetched successfully", BattleResponse.fromEntity(battle, testCases)));
    }

    @GetMapping("/code/{battleCode}")
    public ResponseEntity<ApiResponse<BattleResponse>> getBattleByCode(
            @PathVariable String battleCode,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        Battle battle = battleService.getBattleByCode(battleCode, userId);
        List<BattleTestCase> testCases = battleService.getPublicTestCases(battle.getProblemVersion().getId());
        return ResponseEntity.ok(ApiResponse.success("Battle fetched successfully", BattleResponse.fromEntity(battle, testCases)));
    }

    @PostMapping("/{id}/ready")
    public ResponseEntity<ApiResponse<BattleResponse>> markReady(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        battleService.setReady(id, userId);
        Battle battle = battleService.getBattle(id, userId);
        List<BattleTestCase> testCases = battleService.getPublicTestCases(battle.getProblemVersion().getId());
        return ResponseEntity.ok(ApiResponse.success("Ready status updated successfully", BattleResponse.fromEntity(battle, testCases)));
    }

    @PostMapping("/{id}/submissions")
    public ResponseEntity<ApiResponse<BattleSubmissionResponse>> submitCode(
            @PathVariable Long id,
            @Valid @RequestBody BattleSubmitRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        BattleSubmission submission = battleService.submitCode(id, userId, request.language(), request.sourceCode());
        return ResponseEntity.ok(ApiResponse.success("Code evaluated successfully", BattleSubmissionResponse.fromEntity(submission)));
    }

    @GetMapping("/{id}/submissions")
    public ResponseEntity<ApiResponse<List<BattleSubmissionResponse>>> getSubmissions(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        List<BattleSubmissionResponse> subs = battleService.getBattleSubmissions(id, userId)
                .stream().map(BattleSubmissionResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success("Submissions fetched successfully", subs));
    }

    @PostMapping("/{id}/forfeit")
    public ResponseEntity<ApiResponse<BattleResponse>> forfeit(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        battleService.forfeitBattle(id, userId);
        Battle battle = battleService.getBattle(id, userId);
        List<BattleTestCase> testCases = battleService.getPublicTestCases(battle.getProblemVersion().getId());
        return ResponseEntity.ok(ApiResponse.success("Battle forfeited successfully", BattleResponse.fromEntity(battle, testCases)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<Page<BattleResponse>>> getBattleHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        Page<Battle> battles = battleService.getUserBattles(userId, PageRequest.of(Math.max(0, page), Math.max(1, size)));
        Page<BattleResponse> response = battles.map(b -> BattleResponse.fromEntity(b, null));
        return ResponseEntity.ok(ApiResponse.success("Battle history fetched successfully", response));
    }
}
