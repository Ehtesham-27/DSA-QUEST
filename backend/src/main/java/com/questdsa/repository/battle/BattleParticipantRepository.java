package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BattleParticipantRepository extends JpaRepository<BattleParticipant, Long> {

    @Query("SELECT bp FROM BattleParticipant bp JOIN FETCH bp.user u WHERE bp.battle.id = :battleId AND bp.user.id = :userId")
    Optional<BattleParticipant> findByBattleIdAndUserId(@Param("battleId") Long battleId, @Param("userId") Long userId);

    @Query("SELECT bp FROM BattleParticipant bp JOIN FETCH bp.user u WHERE bp.battle.id = :battleId")
    List<BattleParticipant> findByBattleId(@Param("battleId") Long battleId);
}
