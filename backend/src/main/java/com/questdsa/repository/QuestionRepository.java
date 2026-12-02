package com.questdsa.repository;

import com.questdsa.entity.Question;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Integer>, JpaSpecificationExecutor<Question> {
    List<Question> findByTopicIdOrderByIdAsc(Integer topicId);
    List<Question> findByDifficultyOrderByIdAsc(Question.Difficulty difficulty);

    @EntityGraph(attributePaths = {"topic"})
    List<Question> findAllByOrderByIdAsc();

    long countByTopicId(Integer topicId);
}
