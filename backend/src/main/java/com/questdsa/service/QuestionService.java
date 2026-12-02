package com.questdsa.service;

import com.questdsa.dto.QuestionResponse;
import com.questdsa.entity.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface QuestionService {
    default Page<QuestionResponse> getQuestions(Integer topicId, Question.Difficulty difficulty, String search, Pageable pageable) {
        return getQuestions(topicId, difficulty, null, null, search, pageable);
    }
    Page<QuestionResponse> getQuestions(Integer topicId, Question.Difficulty difficulty, String section, String pattern, String search, Pageable pageable);
    QuestionResponse getQuestionById(Integer id);
    List<QuestionResponse> getQuestionsByTopic(Integer topicId);
    List<QuestionResponse> getQuestionsByDifficulty(Question.Difficulty difficulty);
}
