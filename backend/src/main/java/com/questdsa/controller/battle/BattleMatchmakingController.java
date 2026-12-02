package com.questdsa.controller.battle;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.battle.BattleResponse;
import com.questdsa.dto.battle.MatchmakingRequest;
import com.questdsa.dto.battle.MatchmakingStatusResponse;
import com.questdsa.entity.User;
import com.questdsa.entity.battle.Battle;
import com.questdsa.entity.battle.BattleTestCase;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.battle.BattleService;
import com.questdsa.service.battle.MatchmakingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/battles/matchmaking")
public class BattleMatchmakingController {

    private final MatchmakingService matchmakingService;
    private final BattleService battleService;
    private final UserRepository userRepository;

    @Autowired
    public BattleMatchmakingController(
            MatchmakingService matchmakingService,
            BattleService battleService,
            UserRepository userRepository) {
        this.matchmakingService = matchmakingService;
        this.battleService = battleService;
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

    @PostMapping("/join")
    public ResponseEntity<ApiResponse<MatchmakingStatusResponse>> joinQueue(
            @Valid @RequestBody MatchmakingRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        int duration = request.durationSeconds() > 0 ? request.durationSeconds() : 900;
        MatchmakingService.MatchmakingResult result = matchmakingService.joinQueue(
                userId, request.language(), request.difficulty(), duration
        );

        MatchmakingStatusResponse response = new MatchmakingStatusResponse(
                !result.matched(),
                result.matched(),
                result.matched() ? result.battle().getId() : null,
                result.matched() ? result.battle().getBattleCode() : null,
                request.language(),
                request.difficulty().name(),
                duration
        );

        String message = result.matched() ? "Opponent matched immediately!" : "Entered matchmaking queue";
        return ResponseEntity.ok(ApiResponse.success(message, response));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<MatchmakingStatusResponse>> getStatus(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        MatchmakingService.MatchmakingResult result = matchmakingService.getQueueStatus(userId);

        MatchmakingStatusResponse response = new MatchmakingStatusResponse(
                !result.matched() && result.queueEntry() != null,
                result.matched(),
                result.matched() ? result.battle().getId() : null,
                result.matched() ? result.battle().getBattleCode() : null,
                result.queueEntry() != null ? result.queueEntry().getLanguage() : null,
                result.queueEntry() != null ? result.queueEntry().getDifficulty().name() : null,
                result.queueEntry() != null ? result.queueEntry().getDurationSeconds() : 0
        );

        return ResponseEntity.ok(ApiResponse.success("Queue status fetched", response));
    }

    @DeleteMapping("/queue")
    public ResponseEntity<ApiResponse<Void>> leaveQueue(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        matchmakingService.leaveQueue(userId);
        return ResponseEntity.ok(ApiResponse.success("Left matchmaking queue successfully", null));
    }
}
