package com.questdsa.repository;

import com.questdsa.entity.DailyActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyActivityRepository extends JpaRepository<DailyActivity, Long> {

    List<DailyActivity> findByUserIdOrderByActivityDateDesc(Long userId);

    Optional<DailyActivity> findByUserIdAndActivityDate(Long userId, LocalDate activityDate);

    @Query("SELECT COUNT(d) FROM DailyActivity d WHERE d.user.id = :userId AND d.questionsCompleted > 0")
    long countActiveDaysByUserId(Long userId);

    @Query("SELECT COALESCE(SUM(d.questionsCompleted), 0) FROM DailyActivity d WHERE d.user.id = :userId")
    long sumQuestionsCompletedByUserId(Long userId);

    @Query("SELECT COALESCE(SUM(d.xpEarned), 0) FROM DailyActivity d WHERE d.user.id = :userId")
    long sumXpEarnedByUserId(Long userId);

    @Query("SELECT d.activityDate FROM DailyActivity d WHERE d.user.id = :userId AND d.questionsCompleted > 0 ORDER BY d.activityDate DESC")
    List<LocalDate> findActiveDatesByUserId(Long userId);

    List<DailyActivity> findByUserIdOrderByActivityDateAsc(Long userId);

    List<DailyActivity> findByUserIdAndActivityDateBetweenOrderByActivityDateAsc(Long userId, LocalDate startDate, LocalDate endDate);
}
