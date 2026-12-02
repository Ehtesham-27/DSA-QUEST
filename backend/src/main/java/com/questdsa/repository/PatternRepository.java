package com.questdsa.repository;

import com.questdsa.entity.Pattern;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatternRepository extends JpaRepository<Pattern, Integer> {

    @Query("SELECT p FROM Pattern p LEFT JOIN FETCH p.topic ORDER BY p.id ASC")
    List<Pattern> findAllWithTopicOrderByPatternNumberAsc();

    @Query("SELECT p FROM Pattern p LEFT JOIN FETCH p.topic WHERE LOWER(p.topic.name) = LOWER(:topic) ORDER BY p.id ASC")
    List<Pattern> findByTopicNameIgnoreCaseOrderByIdAsc(@Param("topic") String topic);
}
