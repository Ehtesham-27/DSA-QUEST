package com.questdsa.repository;

import com.questdsa.entity.ActivityType;
import com.questdsa.entity.UserActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserActivityLogRepository extends JpaRepository<UserActivityLog, String> {

    @Query(value = "SELECT l FROM UserActivityLog l LEFT JOIN FETCH l.question LEFT JOIN FETCH l.achievement WHERE l.user.id = :userId ORDER BY l.createdAt DESC",
           countQuery = "SELECT COUNT(l) FROM UserActivityLog l WHERE l.user.id = :userId")
    Page<UserActivityLog> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId, Pageable pageable);

    @Query(value = "SELECT l FROM UserActivityLog l LEFT JOIN FETCH l.question LEFT JOIN FETCH l.achievement WHERE l.user.id = :userId AND l.activityType = :activityType ORDER BY l.createdAt DESC",
           countQuery = "SELECT COUNT(l) FROM UserActivityLog l WHERE l.user.id = :userId AND l.activityType = :activityType")
    Page<UserActivityLog> findByUserIdAndActivityTypeOrderByCreatedAtDesc(@Param("userId") Long userId, @Param("activityType") ActivityType activityType, Pageable pageable);
}
