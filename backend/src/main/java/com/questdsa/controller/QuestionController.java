package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.PageResponse;
import com.questdsa.dto.QuestionResponse;
import com.questdsa.entity.Question;
import com.questdsa.service.QuestionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<QuestionResponse>>> getQuestions(
            @RequestParam(required = false) Integer topicId,
            @RequestParam(required = false) Question.Difficulty difficulty,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) String pattern,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id,asc") String[] sort) {

        Sort sortOrder = Sort.by(Sort.Direction.ASC, "id");
        if (sort != null && sort.length > 0) {
            String property = sort[0];
            Sort.Direction direction = Sort.Direction.ASC;
            if (sort.length > 1 && "desc".equalsIgnoreCase(sort[1])) {
                direction = Sort.Direction.DESC;
            } else if (property.contains(",")) {
                String[] parts = property.split(",");
                property = parts[0];
                if (parts.length > 1 && "desc".equalsIgnoreCase(parts[1])) {
                    direction = Sort.Direction.DESC;
                }
            }
            sortOrder = Sort.by(direction, property);
        }

        Pageable pageable = PageRequest.of(page, size, sortOrder);
        Page<QuestionResponse> questionPage = questionService.getQuestions(topicId, difficulty, section, pattern, search, pageable);
        return ResponseEntity.ok(ApiResponse.success("Questions fetched successfully", PageResponse.of(questionPage)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<QuestionResponse>> getQuestionById(@PathVariable Integer id) {
        QuestionResponse question = questionService.getQuestionById(id);
        return ResponseEntity.ok(ApiResponse.success("Question fetched successfully", question));
    }

    @GetMapping("/topic/{topicId}")
    public ResponseEntity<ApiResponse<List<QuestionResponse>>> getQuestionsByTopic(@PathVariable Integer topicId) {
        List<QuestionResponse> questions = questionService.getQuestionsByTopic(topicId);
        return ResponseEntity.ok(ApiResponse.success("Questions for topic fetched successfully", questions));
    }

    @GetMapping("/difficulty/{difficulty}")
    public ResponseEntity<ApiResponse<List<QuestionResponse>>> getQuestionsByDifficulty(@PathVariable Question.Difficulty difficulty) {
        List<QuestionResponse> questions = questionService.getQuestionsByDifficulty(difficulty);
        return ResponseEntity.ok(ApiResponse.success("Questions for difficulty fetched successfully", questions));
    }
}
