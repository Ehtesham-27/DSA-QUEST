package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleReward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BattleRewardRepository extends JpaRepository<BattleReward, Long> {

    Optional<BattleReward> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);
}
