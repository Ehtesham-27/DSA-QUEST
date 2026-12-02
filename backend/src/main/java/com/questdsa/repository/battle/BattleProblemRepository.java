package com.questdsa.repository.battle;

import com.questdsa.entity.battle.BattleDifficulty;
import com.questdsa.entity.battle.BattleProblem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BattleProblemRepository extends JpaRepository<BattleProblem, Long> {

    Optional<BattleProblem> findBySlug(String slug);

    List<BattleProblem> findByActiveTrue();

    List<BattleProblem> findByActiveTrueAndDifficulty(BattleDifficulty difficulty);

    @Query("SELECT bp FROM BattleProblem bp WHERE bp.active = true AND bp.difficulty = :difficulty ORDER BY FUNCTION('RAND') LIMIT 1")
    Optional<BattleProblem> findRandomActiveByDifficulty(@Param("difficulty") BattleDifficulty difficulty);

    @Query("SELECT bp FROM BattleProblem bp WHERE bp.active = true ORDER BY FUNCTION('RAND') LIMIT 1")
    Optional<BattleProblem> findRandomActive();
}
