package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleRatingHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BattleRatingHistoryRepository extends JpaRepository<BattleRatingHistory, Long> {

    List<BattleRatingHistory> findByUserIdOrderByRecordedAtDesc(Long userId);

    Page<BattleRatingHistory> findByUserIdOrderByRecordedAtDesc(Long userId, Pageable pageable);
}
