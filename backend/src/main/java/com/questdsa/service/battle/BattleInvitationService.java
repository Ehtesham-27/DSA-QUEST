package com.questdsa.service.battle;

import com.questdsa.entity.User;
import com.questdsa.entity.battle.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.battle.BattleInvitationRepository;
import com.questdsa.repository.battle.BattleParticipantRepository;
import com.questdsa.repository.battle.BattleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class BattleInvitationService {

    private final BattleInvitationRepository invitationRepository;
    private final BattleRepository battleRepository;
    private final BattleParticipantRepository participantRepository;
    private final UserRepository userRepository;

    @Autowired
    public BattleInvitationService(
            BattleInvitationRepository invitationRepository,
            BattleRepository battleRepository,
            BattleParticipantRepository participantRepository,
            UserRepository userRepository) {
        this.invitationRepository = invitationRepository;
        this.battleRepository = battleRepository;
        this.participantRepository = participantRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<BattleInvitation> getIncomingInvitations(Long userId) {
        return invitationRepository.findByInviteeIdAndStatusOrderByCreatedAtDesc(userId, InvitationStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<BattleInvitation> getOutgoingInvitations(Long userId) {
        return invitationRepository.findByInviterIdAndStatusOrderByCreatedAtDesc(userId, InvitationStatus.PENDING);
    }

    @Transactional
    public Battle acceptInvitation(Long invitationId, Long userId) {
        BattleInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found with ID: " + invitationId));

        if (!invitation.getInvitee().getId().equals(userId)) {
            throw new SecurityException("You are not authorized to accept this invitation");
        }

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new IllegalStateException("Invitation is no longer pending (Current status: " + invitation.getStatus() + ")");
        }

        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            invitation.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw new IllegalStateException("Invitation has expired");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Battle battle = invitation.getBattle();

        // Check if participant already added
        if (participantRepository.findByBattleIdAndUserId(battle.getId(), userId).isEmpty()) {
            BattleParticipant opponent = new BattleParticipant();
            opponent.setBattle(battle);
            opponent.setUser(user);
            opponent.setRole(ParticipantRole.OPPONENT);
            opponent.setStatus(ParticipantStatus.JOINED);
            participantRepository.save(opponent);
        }

        battle.setStatus(BattleStatus.READY);
        battleRepository.save(battle);

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setRespondedAt(Instant.now());
        invitationRepository.save(invitation);

        return battle;
    }

    @Transactional
    public void declineInvitation(Long invitationId, Long userId) {
        BattleInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found with ID: " + invitationId));

        if (!invitation.getInvitee().getId().equals(userId)) {
            throw new SecurityException("You are not authorized to decline this invitation");
        }

        invitation.setStatus(InvitationStatus.DECLINED);
        invitation.setRespondedAt(Instant.now());
        invitationRepository.save(invitation);

        Battle battle = invitation.getBattle();
        battle.setStatus(BattleStatus.CANCELLED);
        battleRepository.save(battle);
    }

    @Transactional
    public void cancelInvitation(Long invitationId, Long userId) {
        BattleInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found with ID: " + invitationId));

        if (!invitation.getInviter().getId().equals(userId)) {
            throw new SecurityException("You are not authorized to cancel this invitation");
        }

        invitation.setStatus(InvitationStatus.CANCELLED);
        invitation.setRespondedAt(Instant.now());
        invitationRepository.save(invitation);

        Battle battle = invitation.getBattle();
        battle.setStatus(BattleStatus.CANCELLED);
        battleRepository.save(battle);
    }
}
