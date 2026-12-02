package com.questdsa.repository;

import com.questdsa.entity.Roadmap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoadmapRepository extends JpaRepository<Roadmap, Long> {

    @Query("SELECT r FROM Roadmap r WHERE r.user.id = :userId AND r.status = 'ACTIVE' ORDER BY r.createdAt DESC, r.id DESC")
    List<Roadmap> findActiveByUserId(@Param("userId") Long userId);

    default Optional<Roadmap> findFirstActiveByUserId(Long userId) {
        List<Roadmap> list = findActiveByUserId(userId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    List<Roadmap> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Roadmap> findByIdAndUserId(Long id, Long userId);
}
