package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleSubmissionCaseResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BattleSubmissionCaseResultRepository extends JpaRepository<BattleSubmissionCaseResult, Long> {
}
