package com.questdsa.repository;

import com.questdsa.entity.FocusSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface FocusSessionRepository extends JpaRepository<FocusSession, String> {

    @Query("SELECT f FROM FocusSession f LEFT JOIN FETCH f.question q LEFT JOIN FETCH q.topic WHERE f.user.id = :userId ORDER BY f.startedAt DESC")
    List<FocusSession> findByUserIdWithQuestion(Long userId);

    @Query("SELECT f FROM FocusSession f LEFT JOIN FETCH f.question q LEFT JOIN FETCH q.topic WHERE f.id = :id AND f.user.id = :userId")
    Optional<FocusSession> findByIdAndUserIdWithQuestion(String id, Long userId);

    Optional<FocusSession> findByIdAndUserId(String id, Long userId);

    @Query("SELECT f FROM FocusSession f LEFT JOIN FETCH f.question q LEFT JOIN FETCH q.topic WHERE f.user.id = :userId AND f.endedAt IS NULL ORDER BY f.startedAt DESC")
    List<FocusSession> findActiveSessions(Long userId);

    @Query("SELECT COUNT(f) FROM FocusSession f WHERE f.user.id = :userId")
    long countByUserId(Long userId);

    @Query("SELECT COUNT(f) FROM FocusSession f WHERE f.user.id = :userId AND f.completed = true")
    long countCompletedByUserId(Long userId);

    @Query("SELECT COALESCE(SUM(f.durationSeconds), 0) FROM FocusSession f WHERE f.user.id = :userId AND f.completed = true")
    long sumCompletedDurationByUserId(Long userId);

    @Query("SELECT COALESCE(SUM(f.durationSeconds), 0) FROM FocusSession f WHERE f.user.id = :userId AND f.completed = true AND f.startedAt >= :start AND f.startedAt < :end")
    long sumCompletedDurationByUserIdAndDateRange(Long userId, Instant start, Instant end);

    List<FocusSession> findByUserIdAndCompletedTrueOrderByStartedAtAsc(Long userId);

    List<FocusSession> findByUserIdAndCompletedTrueAndStartedAtBetweenOrderByStartedAtAsc(Long userId, Instant start, Instant end);
}
