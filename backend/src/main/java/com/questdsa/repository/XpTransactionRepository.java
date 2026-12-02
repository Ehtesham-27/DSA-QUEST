package com.questdsa.repository;

import com.questdsa.entity.XpTransaction;
import com.questdsa.entity.XpTransactionType;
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
public interface XpTransactionRepository extends JpaRepository<XpTransaction, String> {

    Page<XpTransaction> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<XpTransaction> findByUserIdAndTypeOrderByCreatedAtDesc(Long userId, XpTransactionType type, Pageable pageable);

    @Query("SELECT COALESCE(SUM(x.amount), 0) FROM XpTransaction x WHERE x.user.id = :userId")
    int sumAmountByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(x.amount), 0) FROM XpTransaction x WHERE x.user.id = :userId AND x.type = :type")
    int sumAmountByUserIdAndType(@Param("userId") Long userId, @Param("type") XpTransactionType type);

    @Query("SELECT COALESCE(SUM(x.amount), 0) FROM XpTransaction x WHERE x.user.id = :userId AND x.createdAt >= :startTime")
    int sumAmountByUserIdAndCreatedAtGreaterThanEqual(@Param("userId") Long userId, @Param("startTime") Instant startTime);

    boolean existsByUserIdAndDedupKey(Long userId, String dedupKey);

    Optional<XpTransaction> findByUserIdAndDedupKey(Long userId, String dedupKey);

    long countByUserId(Long userId);

    List<XpTransaction> findByUserIdOrderByCreatedAtAsc(Long userId);
}
