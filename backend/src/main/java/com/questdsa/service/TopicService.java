package com.questdsa.service;

import com.questdsa.dto.TopicResponse;

import java.util.List;

public interface TopicService {
    List<TopicResponse> getAllTopics();
    TopicResponse getTopicById(Integer id);
}
