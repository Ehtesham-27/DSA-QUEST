package com.questdsa.repository;

import com.questdsa.entity.ProgressStatus;
import com.questdsa.entity.Question;
import com.questdsa.entity.UserQuestionProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserQuestionProgressRepository extends JpaRepository<UserQuestionProgress, Long> {

    Optional<UserQuestionProgress> findByUserIdAndQuestionId(Long userId, Integer questionId);

    List<UserQuestionProgress> findByUserId(Long userId);

    List<UserQuestionProgress> findByUserIdOrderByQuestionIdAsc(Long userId);

    boolean existsByUserIdAndQuestionId(Long userId, Integer questionId);

    long countByUserIdAndStatus(Long userId, ProgressStatus status);

    @Query("SELECT COUNT(u) FROM UserQuestionProgress u WHERE u.user.id = :userId AND u.status = :status AND u.question.difficulty = :difficulty")
    long countByUserIdAndStatusAndDifficulty(@Param("userId") Long userId,
                                            @Param("status") ProgressStatus status,
                                            @Param("difficulty") Question.Difficulty difficulty);

    long countByUserIdAndMarkedForRevisionTrue(Long userId);

    long countByUserIdAndMarkedForReattemptTrue(Long userId);

    @Query("SELECT COUNT(u) FROM UserQuestionProgress u WHERE u.user.id = :userId AND u.status = :status AND u.question.topic.id = :topicId")
    long countByUserIdAndStatusAndTopicId(@Param("userId") Long userId,
                                          @Param("status") ProgressStatus status,
                                          @Param("topicId") Integer topicId);

    @Query("SELECT u.question.topic.id, COUNT(u) FROM UserQuestionProgress u WHERE u.user.id = :userId AND u.status = :status GROUP BY u.question.topic.id")
    List<Object[]> countCompletedGroupByTopicId(@Param("userId") Long userId, @Param("status") ProgressStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM UserQuestionProgress u WHERE u.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
