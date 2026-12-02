package com.questdsa.dto.battle;

import com.questdsa.entity.battle.BattleDifficulty;
import com.questdsa.entity.battle.BattleInvitation;
import com.questdsa.entity.battle.InvitationStatus;

import java.time.Instant;

public record BattleInvitationResponse(
        Long id,
        Long battleId,
        String battleCode,
        String inviterUsername,
        String inviterAvatar,
        String inviteeUsername,
        String inviteeAvatar,
        InvitationStatus status,
        String language,
        BattleDifficulty difficulty,
        int durationSeconds,
        Instant expiresAt,
        Instant createdAt
) {
    public static BattleInvitationResponse fromEntity(BattleInvitation inv) {
        return new BattleInvitationResponse(
                inv.getId(),
                inv.getBattle().getId(),
                inv.getBattle().getBattleCode(),
                inv.getInviter().getUsername(),
                inv.getInviter().getAvatar(),
                inv.getInvitee().getUsername(),
                inv.getInvitee().getAvatar(),
                inv.getStatus(),
                inv.getBattle().getLanguage(),
                inv.getBattle().getDifficulty(),
                inv.getBattle().getDurationSeconds(),
                inv.getExpiresAt(),
                inv.getCreatedAt()
        );
    }
}
