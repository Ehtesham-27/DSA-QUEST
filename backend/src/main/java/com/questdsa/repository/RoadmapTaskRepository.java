package com.questdsa.repository;

import com.questdsa.entity.RoadmapTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoadmapTaskRepository extends JpaRepository<RoadmapTask, Long> {

    List<RoadmapTask> findByRoadmapId(Long roadmapId);

    List<RoadmapTask> findByRoadmapDayIdOrderByDisplayOrderAsc(Long roadmapDayId);

    @Query("SELECT rt FROM RoadmapTask rt JOIN FETCH rt.question q LEFT JOIN FETCH q.topic WHERE rt.roadmap.id = :roadmapId ORDER BY rt.displayOrder ASC")
    List<RoadmapTask> findAllWithQuestionByRoadmapId(@Param("roadmapId") Long roadmapId);

    @Query("SELECT rt FROM RoadmapTask rt JOIN FETCH rt.question q LEFT JOIN FETCH q.topic WHERE rt.roadmapDay.id = :roadmapDayId ORDER BY rt.displayOrder ASC")
    List<RoadmapTask> findAllWithQuestionByRoadmapDayId(@Param("roadmapDayId") Long roadmapDayId);
}
