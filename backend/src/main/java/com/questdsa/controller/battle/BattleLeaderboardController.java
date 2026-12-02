package com.questdsa.controller.battle;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.battle.BattleLeaderboardEntry;
import com.questdsa.dto.battle.UserRatingStatsResponse;
import com.questdsa.entity.User;
import com.questdsa.entity.battle.BattleUserRating;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.battle.BattleUserRatingRepository;
import com.questdsa.security.CustomUserDetails;
import com.questdsa.service.battle.EloRatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/battles")
public class BattleLeaderboardController {

    private final BattleUserRatingRepository ratingRepository;
    private final EloRatingService eloRatingService;
    private final UserRepository userRepository;

    @Autowired
    public BattleLeaderboardController(
            BattleUserRatingRepository ratingRepository,
            EloRatingService eloRatingService,
            UserRepository userRepository) {
        this.ratingRepository = ratingRepository;
        this.eloRatingService = eloRatingService;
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

    @GetMapping("/leaderboard")
    public ResponseEntity<ApiResponse<Page<BattleLeaderboardEntry>>> getLeaderboard(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<BattleUserRating> ratings = ratingRepository.findLeaderboard(PageRequest.of(Math.max(0, page), Math.max(1, size)));
        int startRank = page * size + 1;
        AtomicInteger rankCounter = new AtomicInteger(startRank);

        Page<BattleLeaderboardEntry> response = ratings.map(r -> new BattleLeaderboardEntry(
                r.getUser().getId(),
                r.getUser().getUsername(),
                r.getUser().getFullName(),
                r.getUser().getAvatar(),
                r.getRating(),
                r.getWins(),
                r.getLosses(),
                r.getDraws(),
                r.getWinStreak(),
                r.getPeakRating(),
                rankCounter.getAndIncrement()
        ));

        return ResponseEntity.ok(ApiResponse.success("Competitive leaderboard fetched successfully", response));
    }

    @GetMapping("/stats/me")
    public ResponseEntity<ApiResponse<UserRatingStatsResponse>> getMyStats(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BattleUserRating rating = eloRatingService.getOrCreateUserRating(user);
        int totalMatches = rating.getWins() + rating.getLosses() + rating.getDraws();
        double winRate = totalMatches > 0 ? (double) rating.getWins() / totalMatches * 100.0 : 0.0;

        UserRatingStatsResponse response = new UserRatingStatsResponse(
                user.getId(),
                user.getUsername(),
                rating.getRating(),
                rating.getPeakRating(),
                eloRatingService.calculateTier(rating.getRating()),
                rating.getWins(),
                rating.getLosses(),
                rating.getDraws(),
                rating.getWinStreak(),
                rating.getHighestWinStreak(),
                Math.round(winRate * 10.0) / 10.0
        );

        return ResponseEntity.ok(ApiResponse.success("User battle statistics fetched successfully", response));
    }

    @GetMapping("/players/{username}/stats")
    public ResponseEntity<ApiResponse<UserRatingStatsResponse>> getPlayerStats(@PathVariable String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found with username: " + username));

        BattleUserRating rating = eloRatingService.getOrCreateUserRating(user);
        int totalMatches = rating.getWins() + rating.getLosses() + rating.getDraws();
        double winRate = totalMatches > 0 ? (double) rating.getWins() / totalMatches * 100.0 : 0.0;

        UserRatingStatsResponse response = new UserRatingStatsResponse(
                user.getId(),
                user.getUsername(),
                rating.getRating(),
                rating.getPeakRating(),
                eloRatingService.calculateTier(rating.getRating()),
                rating.getWins(),
                rating.getLosses(),
                rating.getDraws(),
                rating.getWinStreak(),
                rating.getHighestWinStreak(),
                Math.round(winRate * 10.0) / 10.0
        );

        return ResponseEntity.ok(ApiResponse.success("Player battle statistics fetched successfully", response));
    }
}
