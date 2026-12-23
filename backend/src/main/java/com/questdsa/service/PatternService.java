package com.questdsa.service;

import com.questdsa.dto.PatternResponse;
import com.questdsa.entity.Pattern;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.PatternRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PatternService {

    private final PatternRepository patternRepository;

    public PatternService(PatternRepository patternRepository) {
        this.patternRepository = patternRepository;
    }

    public List<PatternResponse> getAllPatterns() {
        return patternRepository.findAllWithTopicOrderByPatternNumberAsc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public PatternResponse getPatternById(Integer id) {
        Pattern pattern = patternRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pattern not found with ID: " + id));
        return mapToResponse(pattern);
    }

    public List<PatternResponse> getPatternsByTopic(String topic) {
        return patternRepository.findByTopicNameIgnoreCaseOrderByIdAsc(topic).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private PatternResponse mapToResponse(Pattern p) {
        String topicName = p.getTopic() != null ? p.getTopic().getName() : "";
        return new PatternResponse(
                p.getId(),
                p.getId(),
                topicName,
                p.getPatternName(),
                p.getRecognitionClues(),
                p.getCoreIdea(),
                p.getTypicalComplexity(),
                p.getProblemCount()
        );
    }
}
