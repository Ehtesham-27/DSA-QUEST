package com.questdsa.repository;

import com.questdsa.entity.UserAchievement;
import com.questdsa.entity.UserAchievementId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserAchievementRepository extends JpaRepository<UserAchievement, UserAchievementId> {

    List<UserAchievement> findByIdUserIdOrderByUnlockedAtDesc(Long userId);

    List<UserAchievement> findByIdUserId(Long userId);

    boolean existsByIdUserIdAndIdAchievementId(Long userId, String achievementId);

    long countByIdUserId(Long userId);

    @Query("SELECT ua FROM UserAchievement ua JOIN FETCH ua.achievement WHERE ua.id.userId = :userId ORDER BY ua.unlockedAt DESC")
    List<UserAchievement> findByUserIdWithAchievement(@Param("userId") Long userId);
}
