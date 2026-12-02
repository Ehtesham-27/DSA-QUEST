package com.questdsa.repository.battle;

import com.questdsa.entity.battle.Battle;
import com.questdsa.entity.battle.BattleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface BattleRepository extends JpaRepository<Battle, Long> {

    @Query("SELECT b FROM Battle b JOIN FETCH b.problemVersion pv JOIN FETCH pv.problem p JOIN FETCH b.createdBy cb LEFT JOIN FETCH b.winner w WHERE b.battleCode = :battleCode")
    Optional<Battle> findByBattleCode(@Param("battleCode") String battleCode);

    @Query("SELECT b FROM Battle b JOIN FETCH b.problemVersion pv JOIN FETCH pv.problem p JOIN FETCH b.createdBy cb LEFT JOIN FETCH b.winner w WHERE b.id = :id")
    Optional<Battle> findByIdWithDetails(@Param("id") Long id);

    List<Battle> findByStatusAndEndTimeBefore(BattleStatus status, Instant now);

    @Query(value = "SELECT b FROM Battle b JOIN FETCH b.problemVersion pv JOIN FETCH pv.problem prob JOIN FETCH b.createdBy cb LEFT JOIN FETCH b.winner w JOIN b.participants part WHERE part.user.id = :userId ORDER BY b.createdAt DESC",
           countQuery = "SELECT COUNT(b) FROM Battle b JOIN b.participants part WHERE part.user.id = :userId")
    Page<Battle> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT b FROM Battle b JOIN b.participants p WHERE p.user.id = :userId AND b.status IN (com.questdsa.entity.battle.BattleStatus.WAITING_FOR_OPPONENT, com.questdsa.entity.battle.BattleStatus.READY, com.questdsa.entity.battle.BattleStatus.IN_PROGRESS, com.questdsa.entity.battle.BattleStatus.JUDGING)")
    List<Battle> findActiveBattlesByUserId(@Param("userId") Long userId);
}
