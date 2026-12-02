package com.questdsa.service.battle;

import com.questdsa.entity.User;
import com.questdsa.entity.battle.Battle;
import com.questdsa.entity.battle.BattleRatingHistory;
import com.questdsa.entity.battle.BattleUserRating;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.battle.BattleRatingHistoryRepository;
import com.questdsa.repository.battle.BattleUserRatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EloRatingService {

    private static final int DEFAULT_K_FACTOR = 32;
    private static final int MIN_RATING = 100;
    private static final int INITIAL_RATING = 1200;

    private final BattleUserRatingRepository ratingRepository;
    private final BattleRatingHistoryRepository historyRepository;
    private final UserRepository userRepository;

    @Autowired
    public EloRatingService(BattleUserRatingRepository ratingRepository,
                            BattleRatingHistoryRepository historyRepository,
                            UserRepository userRepository) {
        this.ratingRepository = ratingRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BattleUserRating getOrCreateUserRating(User user) {
        return ratingRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    User managedUser = userRepository.findById(user.getId()).orElse(user);
                    BattleUserRating newRating = new BattleUserRating(managedUser);
                    newRating.setRating(INITIAL_RATING);
                    newRating.setPeakRating(INITIAL_RATING);
                    return ratingRepository.save(newRating);
                });
    }

    public String calculateTier(int rating) {
        if (rating >= 2000) return "MASTER";
        if (rating >= 1800) return "DIAMOND";
        if (rating >= 1600) return "PLATINUM";
        if (rating >= 1400) return "GOLD";
        if (rating >= 1200) return "SILVER";
        return "BRONZE";
    }

    public int calculateDelta(int playerRating, int opponentRating, double actualScore) {
        double expectedScore = 1.0 / (1.0 + Math.pow(10.0, (opponentRating - playerRating) / 400.0));
        return (int) Math.round(DEFAULT_K_FACTOR * (actualScore - expectedScore));
    }

    @Transactional
    public void recordBattleRatingOutcome(Battle battle, User user1, User user2, Double user1Score, Double user2Score) {
        BattleUserRating rating1 = getOrCreateUserRating(user1);
        BattleUserRating rating2 = getOrCreateUserRating(user2);

        int oldR1 = rating1.getRating();
        int oldR2 = rating2.getRating();

        int delta1 = calculateDelta(oldR1, oldR2, user1Score);
        int delta2 = calculateDelta(oldR2, oldR1, user2Score);

        int newR1 = Math.max(MIN_RATING, oldR1 + delta1);
        int newR2 = Math.max(MIN_RATING, oldR2 + delta2);

        // Update User 1 stats
        rating1.setRating(newR1);
        rating1.setPeakRating(Math.max(rating1.getPeakRating(), newR1));
        if (user1Score > 0.5) {
            rating1.setWins(rating1.getWins() + 1);
            rating1.setWinStreak(rating1.getWinStreak() + 1);
            rating1.setHighestWinStreak(Math.max(rating1.getHighestWinStreak(), rating1.getWinStreak()));
        } else if (user1Score < 0.5) {
            rating1.setLosses(rating1.getLosses() + 1);
            rating1.setWinStreak(0);
        } else {
            rating1.setDraws(rating1.getDraws() + 1);
        }
        ratingRepository.save(rating1);

        // Update User 2 stats
        rating2.setRating(newR2);
        rating2.setPeakRating(Math.max(rating2.getPeakRating(), newR2));
        if (user2Score > 0.5) {
            rating2.setWins(rating2.getWins() + 1);
            rating2.setWinStreak(rating2.getWinStreak() + 1);
            rating2.setHighestWinStreak(Math.max(rating2.getHighestWinStreak(), rating2.getWinStreak()));
        } else if (user2Score < 0.5) {
            rating2.setLosses(rating2.getLosses() + 1);
            rating2.setWinStreak(0);
        } else {
            rating2.setDraws(rating2.getDraws() + 1);
        }
        ratingRepository.save(rating2);

        // Persist history records
        BattleRatingHistory history1 = new BattleRatingHistory();
        history1.setBattle(battle);
        history1.setUser(user1);
        history1.setOldRating(oldR1);
        history1.setNewRating(newR1);
        history1.setDelta(delta1);
        historyRepository.save(history1);

        BattleRatingHistory history2 = new BattleRatingHistory();
        history2.setBattle(battle);
        history2.setUser(user2);
        history2.setOldRating(oldR2);
        history2.setNewRating(newR2);
        history2.setDelta(delta2);
        historyRepository.save(history2);
    }
}
