package com.questdsa.repository;

import com.questdsa.entity.RoadmapDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoadmapDayRepository extends JpaRepository<RoadmapDay, Long> {

    List<RoadmapDay> findByRoadmapIdOrderByDayNumberAsc(Long roadmapId);

    Optional<RoadmapDay> findByRoadmapIdAndDayNumber(Long roadmapId, int dayNumber);

    Optional<RoadmapDay> findByRoadmapIdAndScheduledDate(Long roadmapId, LocalDate scheduledDate);

    @Query("SELECT DISTINCT rd FROM RoadmapDay rd LEFT JOIN FETCH rd.tasks t LEFT JOIN FETCH t.question q LEFT JOIN FETCH q.topic WHERE rd.roadmap.id = :roadmapId ORDER BY rd.dayNumber ASC, t.displayOrder ASC")
    List<RoadmapDay> findAllWithTasksByRoadmapId(@Param("roadmapId") Long roadmapId);
}
