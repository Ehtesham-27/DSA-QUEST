package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.TopicResponse;
import com.questdsa.service.TopicService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TopicResponse>>> getAllTopics() {
        List<TopicResponse> topics = topicService.getAllTopics();
        return ResponseEntity.ok(ApiResponse.success("Topics fetched successfully", topics));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TopicResponse>> getTopicById(@PathVariable Integer id) {
        TopicResponse topic = topicService.getTopicById(id);
        return ResponseEntity.ok(ApiResponse.success("Topic fetched successfully", topic));
    }
}
