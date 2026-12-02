package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleSubmission;
import com.questdsa.entity.battle.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BattleSubmissionRepository extends JpaRepository<BattleSubmission, Long> {

    List<BattleSubmission> findByBattleIdOrderBySubmittedAtDesc(Long battleId);

    List<BattleSubmission> findByBattleIdAndUserIdOrderBySubmittedAtDesc(Long battleId, Long userId);

    Optional<BattleSubmission> findTopByBattleIdAndUserIdOrderBySubmittedAtDesc(Long battleId, Long userId);

    List<BattleSubmission> findByStatusIn(List<SubmissionStatus> statuses);
}
