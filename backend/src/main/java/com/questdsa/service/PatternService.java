package com.questdsa.service;

import com.questdsa.dto.PatternResponse;

import java.util.List;

public interface PatternService {
    List<PatternResponse> getAllPatterns();
    PatternResponse getPatternById(Integer id);
    List<PatternResponse> getPatternsByTopic(String topic);
}
