package com.questdsa.service.battle;

import com.questdsa.entity.battle.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BattleService {

    Battle createFriendBattle(Long creatorUserId, String inviteeUsername, BattleDifficulty difficulty,
                              String language, int durationSeconds, Long problemId);

    Battle getBattle(Long battleId, Long currentUserId);

    Battle getBattleByCode(String battleCode, Long currentUserId);

    BattleParticipant setReady(Long battleId, Long currentUserId);

    BattleSubmission submitCode(Long battleId, Long currentUserId, String language, String sourceCode);

    Battle forfeitBattle(Long battleId, Long currentUserId);

    Battle finalizeBattle(Long battleId);

    Page<Battle> getUserBattles(Long userId, Pageable pageable);

    List<BattleProblem> getAvailableProblems();

    BattleProblem getBattleProblem(Long problemId, Long currentUserId);

    List<BattleSubmission> getBattleSubmissions(Long battleId, Long currentUserId);

    List<BattleTestCase> getPublicTestCases(Long problemVersionId);
}
