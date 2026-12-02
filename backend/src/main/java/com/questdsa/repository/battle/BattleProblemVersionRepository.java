package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleProblemVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BattleProblemVersionRepository extends JpaRepository<BattleProblemVersion, Long> {
    Optional<BattleProblemVersion> findByProblemIdAndVersion(Long problemId, int version);
    Optional<BattleProblemVersion> findFirstByProblemIdOrderByVersionDesc(Long problemId);
}
