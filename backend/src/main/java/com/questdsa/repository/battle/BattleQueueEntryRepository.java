package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleDifficulty;
import com.questdsa.entity.battle.BattleQueueEntry;
import com.questdsa.entity.battle.QueueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface BattleQueueEntryRepository extends JpaRepository<BattleQueueEntry, Long> {

    Optional<BattleQueueEntry> findByUserIdAndStatus(Long userId, QueueStatus status);

    Optional<BattleQueueEntry> findTopByUserIdAndStatusOrderByCreatedAtDesc(Long userId, QueueStatus status);

    @Query("SELECT qe FROM BattleQueueEntry qe WHERE qe.status = com.questdsa.entity.battle.QueueStatus.QUEUED AND qe.language = :language AND qe.difficulty = :difficulty AND qe.durationSeconds = :durationSeconds AND qe.user.id != :userId ORDER BY qe.createdAt ASC")
    List<BattleQueueEntry> findCompatibleQueuedEntries(
            @Param("language") String language,
            @Param("difficulty") BattleDifficulty difficulty,
            @Param("durationSeconds") int durationSeconds,
            @Param("userId") Long userId
    );

    List<BattleQueueEntry> findByStatusAndExpiresAtBefore(QueueStatus status, Instant now);
}
