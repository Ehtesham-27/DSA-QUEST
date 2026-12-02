package com.questdsa.service.battle;

import com.questdsa.entity.User;
import com.questdsa.entity.battle.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.battle.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MatchmakingService {

    private static final Logger log = LoggerFactory.getLogger(MatchmakingService.class);

    private final BattleQueueEntryRepository queueEntryRepository;
    private final BattleRepository battleRepository;
    private final BattleParticipantRepository participantRepository;
    private final BattleProblemRepository problemRepository;
    private final BattleProblemVersionRepository versionRepository;
    private final UserRepository userRepository;
    private final EloRatingService eloRatingService;

    @Autowired
    public MatchmakingService(
            BattleQueueEntryRepository queueEntryRepository,
            BattleRepository battleRepository,
            BattleParticipantRepository participantRepository,
            BattleProblemRepository problemRepository,
            BattleProblemVersionRepository versionRepository,
            UserRepository userRepository,
            EloRatingService eloRatingService) {
        this.queueEntryRepository = queueEntryRepository;
        this.battleRepository = battleRepository;
        this.participantRepository = participantRepository;
        this.problemRepository = problemRepository;
        this.versionRepository = versionRepository;
        this.userRepository = userRepository;
        this.eloRatingService = eloRatingService;
    }

    public record MatchmakingResult(boolean matched, Battle battle, BattleQueueEntry queueEntry) {}

    @Transactional
    public MatchmakingResult joinQueue(Long userId, String language, BattleDifficulty difficulty, int durationSeconds) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Check if user already queued
        Optional<BattleQueueEntry> existingQueue = queueEntryRepository.findByUserIdAndStatus(userId, QueueStatus.QUEUED);
        if (existingQueue.isPresent()) {
            BattleQueueEntry entry = existingQueue.get();
            if (entry.getExpiresAt().isAfter(Instant.now())) {
                return new MatchmakingResult(false, null, entry);
            } else {
                entry.setStatus(QueueStatus.EXPIRED);
                queueEntryRepository.save(entry);
            }
        }

        // Get user rating
        BattleUserRating rating = eloRatingService.getOrCreateUserRating(user);

        // Search for compatible queued opponent
        List<BattleQueueEntry> candidates = queueEntryRepository.findCompatibleQueuedEntries(
                language.toLowerCase(), difficulty, durationSeconds, userId
        );

        BattleQueueEntry opponentEntry = null;
        for (BattleQueueEntry candidate : candidates) {
            if (candidate.getExpiresAt().isAfter(Instant.now()) && candidate.getStatus() == QueueStatus.QUEUED) {
                // Fair matching: rating delta <= 300
                if (Math.abs(candidate.getRating() - rating.getRating()) <= 300) {
                    opponentEntry = candidate;
                    break;
                }
            }
        }

        if (opponentEntry != null) {
            // MATCH FOUND!
            User opponent = opponentEntry.getUser();

            // Select problem
            BattleProblem problem = problemRepository.findRandomActiveByDifficulty(difficulty)
                    .or(() -> problemRepository.findRandomActive())
                    .orElseThrow(() -> new IllegalStateException("No active battle problems found"));

            BattleProblemVersion version = versionRepository.findFirstByProblemIdOrderByVersionDesc(problem.getId())
                    .orElseThrow(() -> new IllegalStateException("No version configured for problem " + problem.getId()));

            Battle battle = new Battle();
            battle.setBattleCode(UUID.randomUUID().toString());
            battle.setMode(BattleMode.MATCHMAKING);
            battle.setVisibility(BattleVisibility.PUBLIC);
            battle.setStatus(BattleStatus.READY);
            battle.setProblemVersion(version);
            battle.setLanguage(language.toLowerCase());
            battle.setDifficulty(difficulty);
            battle.setDurationSeconds(durationSeconds);
            battle.setCreatedBy(user);
            battle = battleRepository.save(battle);

            // Add participants
            BattleParticipant p1 = new BattleParticipant();
            p1.setBattle(battle);
            p1.setUser(user);
            p1.setRole(ParticipantRole.CREATOR);
            p1.setStatus(ParticipantStatus.JOINED);
            participantRepository.save(p1);

            BattleParticipant p2 = new BattleParticipant();
            p2.setBattle(battle);
            p2.setUser(opponent);
            p2.setRole(ParticipantRole.OPPONENT);
            p2.setStatus(ParticipantStatus.JOINED);
            participantRepository.save(p2);

            // Mark opponent entry MATCHED
            opponentEntry.setStatus(QueueStatus.MATCHED);
            opponentEntry.setMatchedBattle(battle);
            queueEntryRepository.save(opponentEntry);

            // Create matched entry for current user too
            BattleQueueEntry userEntry = new BattleQueueEntry();
            userEntry.setUser(user);
            userEntry.setLanguage(language.toLowerCase());
            userEntry.setDifficulty(difficulty);
            userEntry.setDurationSeconds(durationSeconds);
            userEntry.setRating(rating.getRating());
            userEntry.setStatus(QueueStatus.MATCHED);
            userEntry.setMatchedBattle(battle);
            userEntry.setExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
            queueEntryRepository.save(userEntry);

            log.info("Matchmaking success! Battle {} created between {} and {}", battle.getBattleCode(), user.getUsername(), opponent.getUsername());
            return new MatchmakingResult(true, battle, userEntry);
        } else {
            // No match found yet, enqueue user
            BattleQueueEntry newEntry = new BattleQueueEntry();
            newEntry.setUser(user);
            newEntry.setLanguage(language.toLowerCase());
            newEntry.setDifficulty(difficulty);
            newEntry.setDurationSeconds(durationSeconds);
            newEntry.setRating(rating.getRating());
            newEntry.setStatus(QueueStatus.QUEUED);
            newEntry.setExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
            newEntry = queueEntryRepository.save(newEntry);

            log.info("User {} enqueued in matchmaking pool (lang: {}, diff: {}, rating: {})", user.getUsername(), language, difficulty, rating.getRating());
            return new MatchmakingResult(false, null, newEntry);
        }
    }

    @Transactional(readOnly = true)
    public MatchmakingResult getQueueStatus(Long userId) {
        Optional<BattleQueueEntry> entryOpt = queueEntryRepository.findByUserIdAndStatus(userId, QueueStatus.QUEUED);
        if (entryOpt.isPresent()) {
            BattleQueueEntry entry = entryOpt.get();
            if (entry.getExpiresAt().isAfter(Instant.now())) {
                return new MatchmakingResult(false, null, entry);
            }
        }

        // Check if recently matched in matchmaking pool
        Optional<BattleQueueEntry> matchedOpt = queueEntryRepository.findTopByUserIdAndStatusOrderByCreatedAtDesc(userId, QueueStatus.MATCHED);
        if (matchedOpt.isPresent() && matchedOpt.get().getMatchedBattle() != null) {
            Battle battle = matchedOpt.get().getMatchedBattle();
            if (battle.getStatus() == BattleStatus.READY || battle.getStatus() == BattleStatus.IN_PROGRESS) {
                return new MatchmakingResult(true, battle, matchedOpt.get());
            }
        }

        return new MatchmakingResult(false, null, null);
    }

    @Transactional
    public void leaveQueue(Long userId) {
        queueEntryRepository.findByUserIdAndStatus(userId, QueueStatus.QUEUED).ifPresent(entry -> {
            entry.setStatus(QueueStatus.CANCELLED);
            queueEntryRepository.save(entry);
            log.info("User {} left matchmaking queue", userId);
        });
    }
}
