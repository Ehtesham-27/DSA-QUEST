package com.questdsa.service.impl;

import com.questdsa.dto.QuestionResponse;
import com.questdsa.entity.Question;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.TopicRepository;
import com.questdsa.service.QuestionService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final TopicRepository topicRepository;

    public QuestionServiceImpl(QuestionRepository questionRepository, TopicRepository topicRepository) {
        this.questionRepository = questionRepository;
        this.topicRepository = topicRepository;
    }

    @Override
    public Page<QuestionResponse> getQuestions(Integer topicId, Question.Difficulty difficulty, String section, String pattern, String search, Pageable pageable) {
        Specification<Question> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (topicId != null) {
                predicates.add(cb.equal(root.get("topic").get("id"), topicId));
            }
            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficulty"), difficulty));
            }
            if (section != null && !section.trim().isEmpty()) {
                predicates.add(cb.equal(root.get("section"), section.trim()));
            }
            if (pattern != null && !pattern.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("patternName")), "%" + pattern.trim().toLowerCase() + "%"));
            }
            if (search != null && !search.trim().isEmpty()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("problem")), searchPattern),
                        cb.like(cb.lower(root.get("keyIdea")), searchPattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return questionRepository.findAll(spec, pageable).map(this::mapToResponse);
    }

    @Override
    public QuestionResponse getQuestionById(Integer id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with ID: " + id));
        return mapToResponse(question);
    }

    @Override
    public List<QuestionResponse> getQuestionsByTopic(Integer topicId) {
        if (!topicRepository.existsById(topicId)) {
            throw new ResourceNotFoundException("Topic not found with ID: " + topicId);
        }
        return questionRepository.findByTopicIdOrderByIdAsc(topicId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<QuestionResponse> getQuestionsByDifficulty(Question.Difficulty difficulty) {
        return questionRepository.findByDifficultyOrderByIdAsc(difficulty).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private QuestionResponse mapToResponse(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getProblem(),
                question.getTopic() != null ? question.getTopic().getName() : null,
                question.getTopic() != null ? question.getTopic().getId() : null,
                question.getSection(),
                question.getDifficulty() != null ? question.getDifficulty().name() : null,
                question.getLink(),
                question.getKeyIdea(),
                question.getPatternName()
        );
    }
}
