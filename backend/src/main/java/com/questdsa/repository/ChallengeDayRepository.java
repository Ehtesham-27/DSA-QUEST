package com.questdsa.repository;

import com.questdsa.entity.ChallengeDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChallengeDayRepository extends JpaRepository<ChallengeDay, Integer> {
    List<ChallengeDay> findAllByOrderByDayNumberAsc();
    Optional<ChallengeDay> findByDayNumber(Integer dayNumber);
}
