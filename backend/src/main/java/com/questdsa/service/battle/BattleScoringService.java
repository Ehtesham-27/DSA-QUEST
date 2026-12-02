package com.questdsa.service.battle;

import com.questdsa.entity.battle.BattleParticipant;
import com.questdsa.entity.battle.ParticipantStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BattleScoringService {

    public static class MatchOutcome {
        private final BattleParticipant winner;
        private final BattleParticipant loser;
        private final boolean draw;
        private final String reason;

        public MatchOutcome(BattleParticipant winner, BattleParticipant loser, boolean draw, String reason) {
            this.winner = winner;
            this.loser = loser;
            this.draw = draw;
            this.reason = reason;
        }

        public BattleParticipant getWinner() { return winner; }
        public BattleParticipant getLoser() { return loser; }
        public boolean isDraw() { return draw; }
        public String getReason() { return reason; }
    }

    public MatchOutcome determineWinner(List<BattleParticipant> participants) {
        if (participants == null || participants.size() != 2) {
            throw new IllegalArgumentException("Battle must have exactly two participants to determine a winner");
        }

        BattleParticipant p1 = participants.get(0);
        BattleParticipant p2 = participants.get(1);

        // 1. Forfeit checks
        if (p1.getStatus() == ParticipantStatus.FORFEITED && p2.getStatus() == ParticipantStatus.FORFEITED) {
            return new MatchOutcome(null, null, true, "Both participants forfeited");
        }
        if (p1.getStatus() == ParticipantStatus.FORFEITED) {
            return new MatchOutcome(p2, p1, false, p1.getUser().getUsername() + " forfeited");
        }
        if (p2.getStatus() == ParticipantStatus.FORFEITED) {
            return new MatchOutcome(p1, p2, false, p2.getUser().getUsername() + " forfeited");
        }

        // 2. Correctness check: Passed test cases count (RULE: Higher passed-test count ALWAYS wins)
        if (p1.getPassedTestCases() > p2.getPassedTestCases()) {
            return new MatchOutcome(p1, p2, false, p1.getUser().getUsername() + " passed more test cases (" + p1.getPassedTestCases() + " vs " + p2.getPassedTestCases() + ")");
        }
        if (p2.getPassedTestCases() > p1.getPassedTestCases()) {
            return new MatchOutcome(p2, p1, false, p2.getUser().getUsername() + " passed more test cases (" + p2.getPassedTestCases() + " vs " + p1.getPassedTestCases() + ")");
        }

        // If neither solved any test cases, it's a draw
        if (p1.getPassedTestCases() == 0 && p2.getPassedTestCases() == 0) {
            return new MatchOutcome(null, null, true, "Neither participant solved any test cases");
        }

        // 3. Performance & Speed check: compared ONLY for fully accepted solutions
        boolean p1FullyAccepted = p1.getTotalTestCases() > 0 && p1.getPassedTestCases() == p1.getTotalTestCases();
        boolean p2FullyAccepted = p2.getTotalTestCases() > 0 && p2.getPassedTestCases() == p2.getTotalTestCases();

        if (p1FullyAccepted && p2FullyAccepted) {
            // Efficiency score comparison
            if (p1.getScore() > p2.getScore()) {
                return new MatchOutcome(p1, p2, false, p1.getUser().getUsername() + " achieved higher efficiency score (" + p1.getScore() + " vs " + p2.getScore() + ")");
            }
            if (p2.getScore() > p1.getScore()) {
                return new MatchOutcome(p2, p1, false, p2.getUser().getUsername() + " achieved higher efficiency score (" + p2.getScore() + " vs " + p1.getScore() + ")");
            }

            // Earliest submission finish time
            if (p1.getFinishTime() != null && p2.getFinishTime() != null) {
                if (p1.getFinishTime().isBefore(p2.getFinishTime())) {
                    return new MatchOutcome(p1, p2, false, p1.getUser().getUsername() + " submitted earlier");
                } else if (p2.getFinishTime().isBefore(p1.getFinishTime())) {
                    return new MatchOutcome(p2, p1, false, p2.getUser().getUsername() + " submitted earlier");
                }
            } else if (p1.getFinishTime() != null) {
                return new MatchOutcome(p1, p2, false, p1.getUser().getUsername() + " completed before deadline");
            } else if (p2.getFinishTime() != null) {
                return new MatchOutcome(p2, p1, false, p2.getUser().getUsername() + " completed before deadline");
            }

            return new MatchOutcome(null, null, true, "Both participants fully solved with identical efficiency and submission time");
        }

        // 4. Partial solutions with identical passed-test count end in a DRAW (performance not compared for partials)
        return new MatchOutcome(null, null, true, "Draw: identical test cases passed (" + p1.getPassedTestCases() + "/" + p1.getTotalTestCases() + ")");
    }
}
