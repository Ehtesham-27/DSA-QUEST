package com.questdsa.repository;

import com.questdsa.entity.RoadmapRevision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoadmapRevisionRepository extends JpaRepository<RoadmapRevision, Long> {
    List<RoadmapRevision> findByRoadmapIdOrderByCreatedAtDesc(Long roadmapId);
}
