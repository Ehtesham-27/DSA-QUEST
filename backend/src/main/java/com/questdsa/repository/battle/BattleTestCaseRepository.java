package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleTestCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BattleTestCaseRepository extends JpaRepository<BattleTestCase, Long> {

    List<BattleTestCase> findByVersionIdOrderByTestOrderAsc(Long versionId);

    List<BattleTestCase> findByVersionIdAndHiddenFalseOrderByTestOrderAsc(Long versionId);
}
