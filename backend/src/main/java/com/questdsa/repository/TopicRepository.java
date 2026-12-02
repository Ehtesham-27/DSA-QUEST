package com.questdsa.repository;

import com.questdsa.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Integer> {
    Optional<Topic> findByStepOrder(int stepOrder);
    Optional<Topic> findByName(String name);
    List<Topic> findAllByOrderByStepOrderAsc();
}
