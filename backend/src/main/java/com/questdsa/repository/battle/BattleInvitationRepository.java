package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleInvitation;
import com.questdsa.entity.battle.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface BattleInvitationRepository extends JpaRepository<BattleInvitation, Long> {

    @Query("SELECT bi FROM BattleInvitation bi JOIN FETCH bi.battle b JOIN FETCH bi.inviter ir JOIN FETCH bi.invitee ie WHERE bi.invitee.id = :inviteeId AND bi.status = :status ORDER BY bi.createdAt DESC")
    List<BattleInvitation> findByInviteeIdAndStatusOrderByCreatedAtDesc(@Param("inviteeId") Long inviteeId, @Param("status") InvitationStatus status);

    @Query("SELECT bi FROM BattleInvitation bi JOIN FETCH bi.battle b JOIN FETCH bi.inviter ir JOIN FETCH bi.invitee ie WHERE bi.inviter.id = :inviterId AND bi.status = :status ORDER BY bi.createdAt DESC")
    List<BattleInvitation> findByInviterIdAndStatusOrderByCreatedAtDesc(@Param("inviterId") Long inviterId, @Param("status") InvitationStatus status);

    Optional<BattleInvitation> findByBattleId(Long battleId);

    List<BattleInvitation> findByStatusAndExpiresAtBefore(InvitationStatus status, Instant now);
}
