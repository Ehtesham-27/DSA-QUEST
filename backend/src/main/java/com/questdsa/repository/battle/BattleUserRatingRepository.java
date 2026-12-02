package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleUserRating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BattleUserRatingRepository extends JpaRepository<BattleUserRating, Long> {

    @Query("SELECT bur FROM BattleUserRating bur JOIN FETCH bur.user u WHERE bur.userId = :userId")
    Optional<BattleUserRating> findByUserId(@Param("userId") Long userId);

    @Query(value = "SELECT bur FROM BattleUserRating bur JOIN FETCH bur.user u ORDER BY bur.rating DESC",
           countQuery = "SELECT COUNT(bur) FROM BattleUserRating bur")
    Page<BattleUserRating> findLeaderboard(Pageable pageable);
}
