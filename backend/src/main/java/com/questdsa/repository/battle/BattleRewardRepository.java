package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleReward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BattleRewardRepository extends JpaRepository<BattleReward, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);
}
