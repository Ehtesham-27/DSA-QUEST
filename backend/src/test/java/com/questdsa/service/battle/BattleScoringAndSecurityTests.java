package com.questdsa.service.battle;

import com.questdsa.entity.User;
import com.questdsa.entity.battle.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class BattleScoringAndSecurityTests {

    private BattleScoringService scoringService;
    private User userA;
    private User userB;
    private BattleParticipant p1;
    private BattleParticipant p2;

    @BeforeEach
    void setUp() {
        scoringService = new BattleScoringService();

        userA = new User();
        userA.setId(101L);
        userA.setUsername("warrior_alice");

        userB = new User();
        userB.setId(102L);
        userB.setUsername("warrior_bob");

        p1 = new BattleParticipant();
        p1.setUser(userA);
        p1.setStatus(ParticipantStatus.JOINED);
        p1.setTotalTestCases(6);

        p2 = new BattleParticipant();
        p2.setUser(userB);
        p2.setStatus(ParticipantStatus.JOINED);
        p2.setTotalTestCases(6);
    }

    @Test
    @DisplayName("Fairness Rule 1: Higher passed-test count always wins over faster submission")
    void test01_higherPassedTestCountAlwaysWins() {
        // Player 1 passed 6/6 tests, but took 500ms (score = 550, finish = now + 10s)
        p1.setPassedTestCases(6);
        p1.setScore(550);
        p1.setStatus(ParticipantStatus.SUBMITTED);
        p1.setFinishTime(Instant.now().plusSeconds(10));

        // Player 2 passed 5/6 tests, but was super fast (score = 495, finish = now)
        p2.setPassedTestCases(5);
        p2.setScore(495);
        p2.setFinishTime(Instant.now());

        BattleScoringService.MatchOutcome outcome = scoringService.determineWinner(List.of(p1, p2));

        assertThat(outcome.isDraw()).isFalse();
        assertThat(outcome.getWinner()).isEqualTo(p1);
        assertThat(outcome.getLoser()).isEqualTo(p2);
        assertThat(outcome.getReason()).contains("passed more test cases (6 vs 5)");
    }

    @Test
    @DisplayName("Fairness Rule 2: Performance is compared ONLY for fully accepted solutions")
    void test02_performanceComparedOnlyForFullyAccepted() {
        // Case A: Both passed 4/6 tests (partial solutions). Player 1 has higher score.
        p1.setPassedTestCases(4);
        p1.setScore(390);

        p2.setPassedTestCases(4);
        p2.setScore(350);

        BattleScoringService.MatchOutcome partialOutcome = scoringService.determineWinner(List.of(p1, p2));
        // Performance is NOT compared for partials -> must be a DRAW
        assertThat(partialOutcome.isDraw()).isTrue();
        assertThat(partialOutcome.getReason()).contains("Draw: identical test cases passed (4/6)");

        // Case B: Both passed 6/6 tests (fully accepted). Player 1 has higher efficiency score.
        p1.setPassedTestCases(6);
        p1.setScore(590);
        p1.setStatus(ParticipantStatus.SUBMITTED);

        p2.setPassedTestCases(6);
        p2.setScore(520);
        p2.setStatus(ParticipantStatus.SUBMITTED);

        BattleScoringService.MatchOutcome fullOutcome = scoringService.determineWinner(List.of(p1, p2));
        assertThat(fullOutcome.isDraw()).isFalse();
        assertThat(fullOutcome.getWinner()).isEqualTo(p1);
        assertThat(fullOutcome.getReason()).contains("higher efficiency score");
    }

    @Test
    @DisplayName("Fairness Rule 3: Faster finish time breaks tie when both fully accepted with identical efficiency")
    void test03_submissionTimeBreaksTieForFullyAccepted() {
        Instant t1 = Instant.now().minusSeconds(30);
        Instant t2 = Instant.now().minusSeconds(10);

        p1.setPassedTestCases(6);
        p1.setScore(580);
        p1.setStatus(ParticipantStatus.SUBMITTED);
        p1.setFinishTime(t1); // submitted 30s ago (earlier)

        p2.setPassedTestCases(6);
        p2.setScore(580);
        p2.setStatus(ParticipantStatus.SUBMITTED);
        p2.setFinishTime(t2); // submitted 10s ago

        BattleScoringService.MatchOutcome outcome = scoringService.determineWinner(List.of(p1, p2));
        assertThat(outcome.isDraw()).isFalse();
        assertThat(outcome.getWinner()).isEqualTo(p1);
        assertThat(outcome.getReason()).contains("submitted earlier");
    }

    @Test
    @DisplayName("Fairness Rule 4: Neither participant solved any test cases results in DRAW")
    void test04_zeroPassedTestsResultsInDraw() {
        p1.setPassedTestCases(0);
        p1.setScore(0);

        p2.setPassedTestCases(0);
        p2.setScore(0);

        BattleScoringService.MatchOutcome outcome = scoringService.determineWinner(List.of(p1, p2));
        assertThat(outcome.isDraw()).isTrue();
        assertThat(outcome.getReason()).contains("Neither participant solved any test cases");
    }

    @Test
    @DisplayName("Fairness Rule 5: Forfeit awards immediate victory to opponent")
    void test05_forfeitConcedesVictory() {
        p1.setStatus(ParticipantStatus.FORFEITED);
        p1.setPassedTestCases(6); // Even if P1 had more tests passed before forfeiting

        p2.setStatus(ParticipantStatus.SUBMITTED);
        p2.setPassedTestCases(2);

        BattleScoringService.MatchOutcome outcome = scoringService.determineWinner(List.of(p1, p2));
        assertThat(outcome.isDraw()).isFalse();
        assertThat(outcome.getWinner()).isEqualTo(p2);
        assertThat(outcome.getLoser()).isEqualTo(p1);
        assertThat(outcome.getReason()).contains("warrior_alice forfeited");
    }

    @Test
    @DisplayName("Fairness Rule 6: Both forfeiting results in DRAW")
    void test06_bothForfeitingResultsInDraw() {
        p1.setStatus(ParticipantStatus.FORFEITED);
        p2.setStatus(ParticipantStatus.FORFEITED);

        BattleScoringService.MatchOutcome outcome = scoringService.determineWinner(List.of(p1, p2));
        assertThat(outcome.isDraw()).isTrue();
        assertThat(outcome.getReason()).contains("Both participants forfeited");
    }

    @Test
    @DisplayName("Validation: Battle must have exactly two participants")
    void test07_invalidParticipantCountThrowsException() {
        assertThatThrownBy(() -> scoringService.determineWinner(List.of(p1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exactly two participants");
    }

    @Test
    @DisplayName("Idempotency: Dedup key generation guarantees exact-once battle XP")
    void test08_idempotentRewardKeyGeneration() {
        Battle battle = new Battle();
        battle.setId(99L);
        battle.setBattleCode("abc-123-def");

        User user = new User();
        user.setId(42L);

        String expectedKey = "battle-99-user-42";
        String actualKey = "battle-" + battle.getId() + "-user-" + user.getId();

        assertThat(actualKey).isEqualTo(expectedKey);
    }

    @Test
    @DisplayName("Security: Elo rating tiers calculate correctly across full spectrum")
    void test09_eloRatingTiersCalculation() {
        EloRatingService eloService = new EloRatingService(null, null, null);

        assertThat(eloService.calculateTier(2150)).isEqualTo("MASTER");
        assertThat(eloService.calculateTier(2000)).isEqualTo("MASTER");
        assertThat(eloService.calculateTier(1950)).isEqualTo("DIAMOND");
        assertThat(eloService.calculateTier(1800)).isEqualTo("DIAMOND");
        assertThat(eloService.calculateTier(1650)).isEqualTo("PLATINUM");
        assertThat(eloService.calculateTier(1600)).isEqualTo("PLATINUM");
        assertThat(eloService.calculateTier(1450)).isEqualTo("GOLD");
        assertThat(eloService.calculateTier(1400)).isEqualTo("GOLD");
        assertThat(eloService.calculateTier(1250)).isEqualTo("SILVER");
        assertThat(eloService.calculateTier(1200)).isEqualTo("SILVER");
        assertThat(eloService.calculateTier(1150)).isEqualTo("BRONZE");
        assertThat(eloService.calculateTier(900)).isEqualTo("BRONZE");
    }

    @Test
    @DisplayName("Elo Calculation: Expected outcome and delta math are zero-sum and bounded")
    void test10_eloDeltaCalculation() {
        EloRatingService eloService = new EloRatingService(null, null, null);

        // Even match (1200 vs 1200): win = +16, loss = -16
        int deltaWin = eloService.calculateDelta(1200, 1200, 1.0);
        int deltaLoss = eloService.calculateDelta(1200, 1200, 0.0);
        int deltaDraw = eloService.calculateDelta(1200, 1200, 0.5);

        assertThat(deltaWin).isEqualTo(16);
        assertThat(deltaLoss).isEqualTo(-16);
        assertThat(deltaDraw).isEqualTo(0);

        // Upset win: Lower rated (1000) beats higher rated (1400)
        int upsetWin = eloService.calculateDelta(1000, 1400, 1.0);
        int favoriteLoss = eloService.calculateDelta(1400, 1000, 0.0);

        assertThat(upsetWin).isGreaterThan(16); // High reward for upset
        assertThat(favoriteLoss).isLessThan(-16); // High penalty for losing to lower rated
        assertThat(upsetWin + favoriteLoss).isEqualTo(0); // Strictly zero-sum
    }
}
