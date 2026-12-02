package com.questdsa.repository;

import com.questdsa.entity.RevisionRecord;
import com.questdsa.entity.RevisionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RevisionRecordRepository extends JpaRepository<RevisionRecord, String> {

    @Query("SELECT r FROM RevisionRecord r JOIN FETCH r.question q LEFT JOIN FETCH q.topic WHERE r.user.id = :userId ORDER BY r.createdAt DESC")
    List<RevisionRecord> findByUserIdWithQuestion(Long userId);

    @Query("SELECT r FROM RevisionRecord r JOIN FETCH r.question q LEFT JOIN FETCH q.topic WHERE r.user.id = :userId AND r.status = :status ORDER BY r.createdAt DESC")
    List<RevisionRecord> findByUserIdAndStatusWithQuestion(Long userId, RevisionStatus status);

    @Query("SELECT r FROM RevisionRecord r JOIN FETCH r.question q LEFT JOIN FETCH q.topic WHERE r.user.id = :userId AND r.scheduledDate = :scheduledDate ORDER BY r.createdAt DESC")
    List<RevisionRecord> findByUserIdAndScheduledDateWithQuestion(Long userId, LocalDate scheduledDate);

    @Query("SELECT r FROM RevisionRecord r JOIN FETCH r.question q LEFT JOIN FETCH q.topic WHERE r.user.id = :userId AND r.status = :status AND r.scheduledDate = :scheduledDate ORDER BY r.createdAt DESC")
    List<RevisionRecord> findByUserIdAndStatusAndScheduledDateWithQuestion(Long userId, RevisionStatus status, LocalDate scheduledDate);

    @Query("SELECT r FROM RevisionRecord r JOIN FETCH r.question q LEFT JOIN FETCH q.topic WHERE r.user.id = :userId AND r.status = :status AND r.scheduledDate >= :date ORDER BY r.scheduledDate ASC, r.createdAt DESC")
    List<RevisionRecord> findUpcomingRevisions(Long userId, RevisionStatus status, LocalDate date);

    @Query("SELECT r FROM RevisionRecord r JOIN FETCH r.question q LEFT JOIN FETCH q.topic WHERE r.id = :id AND r.user.id = :userId")
    Optional<RevisionRecord> findByIdAndUserIdWithQuestion(String id, Long userId);

    Optional<RevisionRecord> findByIdAndUserId(String id, Long userId);

    boolean existsByUserIdAndQuestionIdAndStatusNot(Long userId, Integer questionId, RevisionStatus status);

    long countByUserIdAndStatus(Long userId, RevisionStatus status);

    void deleteByIdAndUserId(String id, Long userId);
}
