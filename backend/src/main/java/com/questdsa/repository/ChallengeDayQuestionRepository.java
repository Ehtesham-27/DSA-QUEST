package com.questdsa.repository;

import com.questdsa.entity.ChallengeDayQuestion;
import com.questdsa.entity.ChallengeDayQuestionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChallengeDayQuestionRepository extends JpaRepository<ChallengeDayQuestion, ChallengeDayQuestionId> {

    @Query("SELECT cdq FROM ChallengeDayQuestion cdq JOIN FETCH cdq.question q LEFT JOIN FETCH q.topic WHERE cdq.challengeDay.dayNumber = :dayNumber ORDER BY cdq.displayOrder ASC")
    List<ChallengeDayQuestion> findByDayNumberWithQuestion(Integer dayNumber);

    @Query("SELECT cdq FROM ChallengeDayQuestion cdq JOIN FETCH cdq.question q LEFT JOIN FETCH q.topic ORDER BY cdq.challengeDay.dayNumber ASC, cdq.displayOrder ASC")
    List<ChallengeDayQuestion> findAllWithQuestion();

    @Query("SELECT cdq FROM ChallengeDayQuestion cdq JOIN FETCH cdq.challengeDay WHERE cdq.question.id = :questionId")
    List<ChallengeDayQuestion> findByQuestionId(Integer questionId);
}
