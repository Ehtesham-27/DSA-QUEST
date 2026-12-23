package com.questdsa.service;

import com.questdsa.dto.TopicResponse;
import com.questdsa.entity.Topic;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TopicService {

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;

    public TopicService(TopicRepository topicRepository, QuestionRepository questionRepository) {
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
    }

    public List<TopicResponse> getAllTopics() {
        return topicRepository.findAllByOrderByStepOrderAsc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public TopicResponse getTopicById(Integer id) {
        Topic topic = topicRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found with ID: " + id));
        return mapToResponse(topic);
    }

    private TopicResponse mapToResponse(Topic topic) {
        int count = (int) questionRepository.countByTopicId(topic.getId());
        return new TopicResponse(
                topic.getId(),
                topic.getStepOrder(),
                topic.getName(),
                topic.getSectionsSummary(),
                topic.getWhyThisOrder(),
                count
        );
    }
}
