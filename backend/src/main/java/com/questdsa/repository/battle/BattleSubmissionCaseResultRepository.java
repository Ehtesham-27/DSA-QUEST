package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleSubmissionCaseResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BattleSubmissionCaseResultRepository extends JpaRepository<BattleSubmissionCaseResult, Long> {

    List<BattleSubmissionCaseResult> findBySubmissionId(Long submissionId);
}
