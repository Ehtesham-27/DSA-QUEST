package com.questdsa.service.battle;

import com.questdsa.entity.User;
import com.questdsa.entity.battle.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.execution.CodeExecutionProvider;
import com.questdsa.execution.CodeExecutionService;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.battle.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BattleServiceImpl implements BattleService {

    private static final Logger log = LoggerFactory.getLogger(BattleServiceImpl.class);

    private final BattleRepository battleRepository;
    private final BattleParticipantRepository participantRepository;
    private final BattleInvitationRepository invitationRepository;
    private final BattleProblemRepository problemRepository;
    private final BattleProblemVersionRepository versionRepository;
    private final BattleTestCaseRepository testCaseRepository;
    private final BattleSubmissionRepository submissionRepository;
    private final BattleSubmissionCaseResultRepository caseResultRepository;
    private final UserRepository userRepository;
    private final CodeExecutionService executionService;
    private final BattleScoringService scoringService;
    private final EloRatingService eloRatingService;
    private final BattleRewardService rewardService;

    @Autowired
    public BattleServiceImpl(
            BattleRepository battleRepository,
            BattleParticipantRepository participantRepository,
            BattleInvitationRepository invitationRepository,
            BattleProblemRepository problemRepository,
            BattleProblemVersionRepository versionRepository,
            BattleTestCaseRepository testCaseRepository,
            BattleSubmissionRepository submissionRepository,
            BattleSubmissionCaseResultRepository caseResultRepository,
            UserRepository userRepository,
            CodeExecutionService executionService,
            BattleScoringService scoringService,
            EloRatingService eloRatingService,
            BattleRewardService rewardService) {
        this.battleRepository = battleRepository;
        this.participantRepository = participantRepository;
        this.invitationRepository = invitationRepository;
        this.problemRepository = problemRepository;
        this.versionRepository = versionRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.caseResultRepository = caseResultRepository;
        this.userRepository = userRepository;
        this.executionService = executionService;
        this.scoringService = scoringService;
        this.eloRatingService = eloRatingService;
        this.rewardService = rewardService;
    }

    @Override
    @Transactional
    public Battle createFriendBattle(Long creatorUserId, String inviteeUsername, BattleDifficulty difficulty,
                                     String language, int durationSeconds, Long problemId) {
        User creator = userRepository.findById(creatorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Creator user not found"));

        User invitee = userRepository.findByUsername(inviteeUsername.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Opponent with username '" + inviteeUsername + "' not found"));

        if (creator.getId().equals(invitee.getId())) {
            throw new IllegalArgumentException("You cannot challenge yourself to a battle");
        }

        // Prevent duplicate pending invitations to the same friend
        boolean alreadyPending = invitationRepository.findByInviterIdAndStatusOrderByCreatedAtDesc(creator.getId(), InvitationStatus.PENDING)
                .stream().anyMatch(inv -> inv.getInvitee().getId().equals(invitee.getId()) && inv.getExpiresAt().isAfter(Instant.now()));
        if (alreadyPending) {
            throw new IllegalStateException("You already have an active pending invitation to " + inviteeUsername);
        }

        // Select problem version
        BattleProblem problem;
        if (problemId != null) {
            problem = problemRepository.findById(problemId)
                    .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        } else {
            problem = problemRepository.findRandomActiveByDifficulty(difficulty)
                    .or(() -> problemRepository.findRandomActive())
                    .orElseThrow(() -> new IllegalStateException("No active battle problems found"));
        }

        BattleProblemVersion version = versionRepository.findFirstByProblemIdOrderByVersionDesc(problem.getId())
                .orElseThrow(() -> new IllegalStateException("No version configured for battle problem " + problem.getId()));

        Battle battle = new Battle();
        battle.setBattleCode(UUID.randomUUID().toString());
        battle.setMode(BattleMode.FRIEND);
        battle.setVisibility(BattleVisibility.PRIVATE);
        battle.setStatus(BattleStatus.WAITING_FOR_OPPONENT);
        battle.setProblemVersion(version);
        battle.setLanguage(language.toLowerCase());
        battle.setDifficulty(difficulty);
        battle.setDurationSeconds(durationSeconds);
        battle.setCreatedBy(creator);
        battle = battleRepository.save(battle);

        // Creator participant
        BattleParticipant creatorParticipant = new BattleParticipant();
        creatorParticipant.setBattle(battle);
        creatorParticipant.setUser(creator);
        creatorParticipant.setRole(ParticipantRole.CREATOR);
        creatorParticipant.setStatus(ParticipantStatus.JOINED);
        creatorParticipant = participantRepository.save(creatorParticipant);
        battle.getParticipants().add(creatorParticipant);

        // Invitation
        BattleInvitation invitation = new BattleInvitation();
        invitation.setBattle(battle);
        invitation.setInviter(creator);
        invitation.setInvitee(invitee);
        invitation.setStatus(InvitationStatus.PENDING);
        invitation.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        invitationRepository.save(invitation);

        log.info("Created friend battle {} between {} and {}", battle.getBattleCode(), creator.getUsername(), invitee.getUsername());
        return battle;
    }

    @Override
    @Transactional(readOnly = true)
    public Battle getBattle(Long battleId, Long currentUserId) {
        Battle battle = battleRepository.findByIdWithDetails(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found with ID: " + battleId));
        List<BattleParticipant> participants = participantRepository.findByBattleId(battleId);
        battle.setParticipants(participants);
        validateBattleAccess(battle, currentUserId);
        return battle;
    }

    @Override
    @Transactional(readOnly = true)
    public Battle getBattleByCode(String battleCode, Long currentUserId) {
        Battle battle = battleRepository.findByBattleCode(battleCode)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found with code: " + battleCode));
        List<BattleParticipant> participants = participantRepository.findByBattleId(battle.getId());
        battle.setParticipants(participants);
        validateBattleAccess(battle, currentUserId);
        return battle;
    }

    private void validateBattleAccess(Battle battle, Long currentUserId) {
        if (battle.getVisibility() == BattleVisibility.PRIVATE) {
            boolean isParticipant = battle.getParticipants().stream()
                    .anyMatch(p -> p.getUser().getId().equals(currentUserId));
            boolean isInvited = invitationRepository.findByBattleId(battle.getId())
                    .map(inv -> inv.getInvitee().getId().equals(currentUserId) || inv.getInviter().getId().equals(currentUserId))
                    .orElse(false);

            if (!isParticipant && !isInvited && !battle.getCreatedBy().getId().equals(currentUserId)) {
                throw new org.springframework.security.access.AccessDeniedException("You do not have access to this private battle");
            }
        }
    }

    @Override
    @Transactional
    public BattleParticipant setReady(Long battleId, Long currentUserId) {
        Battle battle = battleRepository.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found"));

        BattleParticipant participant = participantRepository.findByBattleIdAndUserId(battleId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Participant not found in this battle"));

        participant.setStatus(ParticipantStatus.READY);
        participant = participantRepository.save(participant);

        List<BattleParticipant> allParticipants = participantRepository.findByBattleId(battleId);
        boolean allReady = allParticipants.size() == 2 && allParticipants.stream().allMatch(p -> p.getStatus() == ParticipantStatus.READY);

        if (allReady) {
            battle.setStatus(BattleStatus.IN_PROGRESS);
            battle.setStartTime(Instant.now());
            battle.setEndTime(Instant.now().plusSeconds(battle.getDurationSeconds()));
            battleRepository.save(battle);

            for (BattleParticipant p : allParticipants) {
                p.setStatus(ParticipantStatus.IN_PROGRESS);
                participantRepository.save(p);
            }
            log.info("Battle {} started. Start time: {}, End time: {}", battle.getBattleCode(), battle.getStartTime(), battle.getEndTime());
        }

        return participant;
    }

    @Override
    @Transactional
    public BattleSubmission submitCode(Long battleId, Long currentUserId, String language, String sourceCode) {
        Battle battle = battleRepository.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found"));

        if (battle.getStatus() != BattleStatus.IN_PROGRESS) {
            throw new IllegalStateException("Battle is not in progress (Current status: " + battle.getStatus() + ")");
        }

        Instant now = Instant.now();
        // Server authoritative clock: allow 5-second grace period for network latency
        if (battle.getEndTime() != null && now.isAfter(battle.getEndTime().plusSeconds(5))) {
            finalizeBattle(battleId);
            throw new IllegalStateException("Battle time limit has expired");
        }

        // Prevent duplicate concurrent or rapid-fire submissions
        Optional<BattleSubmission> lastSubOpt = submissionRepository.findTopByBattleIdAndUserIdOrderBySubmittedAtDesc(battleId, currentUserId);
        if (lastSubOpt.isPresent()) {
            BattleSubmission lastSub = lastSubOpt.get();
            if (lastSub.getStatus() == SubmissionStatus.RUNNING) {
                throw new IllegalStateException("Your previous submission is still being evaluated. Please wait.");
            }
            long secondsSinceLast = java.time.Duration.between(lastSub.getSubmittedAt(), now).getSeconds();
            if (secondsSinceLast < 2) {
                throw new IllegalStateException("Submission rate limit exceeded. Please wait a moment between submissions.");
            }
        }

        // Ensure mock provider is strictly prohibited for ranked public matchmaking battles
        if (battle.getMode() == BattleMode.MATCHMAKING) {
            CodeExecutionProvider activeProvider = executionService.getActiveProvider();
            if ("MOCK".equalsIgnoreCase(activeProvider.getProviderName())) {
                throw new IllegalStateException("Ranked matchmaking battles require an authentic code execution provider (Judge0 CE). Mock provider is disabled for ranked battles.");
            }
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BattleParticipant participant = participantRepository.findByBattleIdAndUserId(battleId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Participant not found"));

        // Load all test cases (both public and hidden)
        List<BattleTestCase> testCases = testCaseRepository.findByVersionIdOrderByTestOrderAsc(battle.getProblemVersion().getId());

        BattleSubmission submission = new BattleSubmission();
        submission.setBattle(battle);
        submission.setUser(user);
        submission.setLanguage(language);
        submission.setSourceCode(sourceCode);
        submission.setStatus(SubmissionStatus.RUNNING);
        submission.setTotalTestCases(testCases.size());
        submission = submissionRepository.save(submission);

        CodeExecutionService.BatchExecutionOutcome outcome = executionService.executeSubmission(
                submission,
                testCases,
                battle.getProblemVersion().getTimeLimitMs(),
                battle.getProblemVersion().getMemoryLimitMb(),
                battle.getProblemVersion().getProblem().getSlug()
        );

        // Save case results
        for (BattleSubmissionCaseResult cr : outcome.getCaseResults()) {
            caseResultRepository.save(cr);
        }

        submission.setStatus(SubmissionStatus.COMPLETED);
        submission.setVerdict(outcome.getOverallVerdict());
        submission.setPassedTestCases(outcome.getPassedCount());
        submission.setTotalTestCases(outcome.getTotalCount());
        submission.setRuntimeMs(outcome.getTotalRuntimeMs());
        submission.setMemoryKb(outcome.getMaxMemoryKb());
        submission.setErrorMessage(outcome.getErrorMessage());
        submission.setJudgedAt(Instant.now());
        submission = submissionRepository.save(submission);

        // Update participant performance (only upgrade if better pass count or higher score, and NOT an internal provider error)
        if (outcome.getOverallVerdict() != BattleVerdict.INTERNAL_ERROR && outcome.getPassedCount() >= participant.getPassedTestCases()) {
            participant.setPassedTestCases(outcome.getPassedCount());
            participant.setTotalTestCases(outcome.getTotalCount());
            // Score formula: passed cases * 100 - (runtimeMs / 10)
            int score = (outcome.getPassedCount() * 100) - Math.min(50, outcome.getTotalRuntimeMs() / 10);
            participant.setScore(Math.max(0, score));
            if (outcome.getOverallVerdict() == BattleVerdict.ACCEPTED) {
                participant.setStatus(ParticipantStatus.SUBMITTED);
                participant.setFinishTime(Instant.now());
            }
            participantRepository.save(participant);
        }

        // If both participants submitted with 100% accepted, or time expired, finalize immediately
        List<BattleParticipant> participants = participantRepository.findByBattleId(battleId);
        boolean bothSolved = participants.size() == 2 && participants.stream().allMatch(p -> p.getStatus() == ParticipantStatus.SUBMITTED);
        if (bothSolved) {
            finalizeBattle(battleId);
        }

        return submission;
    }

    @Override
    @Transactional
    public Battle forfeitBattle(Long battleId, Long currentUserId) {
        Battle battle = battleRepository.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found"));

        BattleParticipant participant = participantRepository.findByBattleIdAndUserId(battleId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Participant not found"));

        participant.setStatus(ParticipantStatus.FORFEITED);
        participantRepository.save(participant);

        return finalizeBattle(battleId);
    }

    @Override
    @Transactional
    public Battle finalizeBattle(Long battleId) {
        Battle battle = battleRepository.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found"));

        if (battle.getStatus() == BattleStatus.COMPLETED || battle.getStatus() == BattleStatus.CANCELLED) {
            return battle;
        }

        List<BattleParticipant> participants = participantRepository.findByBattleId(battleId);
        if (participants.size() < 2) {
            battle.setStatus(BattleStatus.CANCELLED);
            return battleRepository.save(battle);
        }

        BattleScoringService.MatchOutcome outcome = scoringService.determineWinner(participants);
        battle.setStatus(BattleStatus.COMPLETED);

        if (outcome.isDraw()) {
            battle.setDraw(true);
            battle.setWinner(null);
            for (BattleParticipant p : participants) {
                int xp = rewardService.awardBattleXp(battle, p.getUser(), false, true);
                p.setXpAwarded(xp);
                participantRepository.save(p);
            }
            // Elo draw for matchmaking
            if (battle.getMode() == BattleMode.MATCHMAKING) {
                eloRatingService.recordBattleRatingOutcome(battle, participants.get(0).getUser(), participants.get(1).getUser(), 0.5, 0.5);
            }
        } else {
            battle.setDraw(false);
            battle.setWinner(outcome.getWinner().getUser());

            // Winner XP & Rating
            int winXp = rewardService.awardBattleXp(battle, outcome.getWinner().getUser(), true, false);
            outcome.getWinner().setXpAwarded(winXp);
            participantRepository.save(outcome.getWinner());

            // Loser XP
            int loseXp = rewardService.awardBattleXp(battle, outcome.getLoser().getUser(), false, false);
            outcome.getLoser().setXpAwarded(loseXp);
            participantRepository.save(outcome.getLoser());

            // Elo updates for ranked matches
            if (battle.getMode() == BattleMode.MATCHMAKING) {
                eloRatingService.recordBattleRatingOutcome(battle, outcome.getWinner().getUser(), outcome.getLoser().getUser(), 1.0, 0.0);
            }
        }

        return battleRepository.save(battle);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Battle> getUserBattles(Long userId, Pageable pageable) {
        return battleRepository.findByUserId(userId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BattleProblem> getAvailableProblems() {
        return problemRepository.findByActiveTrue();
    }

    @Override
    @Transactional(readOnly = true)
    public BattleProblem getBattleProblem(Long problemId, Long currentUserId) {
        return problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found with ID: " + problemId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BattleSubmission> getBattleSubmissions(Long battleId, Long currentUserId) {
        return submissionRepository.findByBattleIdAndUserIdOrderBySubmittedAtDesc(battleId, currentUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BattleTestCase> getPublicTestCases(Long problemVersionId) {
        // Strictly return only visible test cases; never expose hidden test cases!
        return testCaseRepository.findByVersionIdAndHiddenFalseOrderByTestOrderAsc(problemVersionId);
    }
}
