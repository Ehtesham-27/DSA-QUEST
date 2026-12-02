package com.questdsa.dto;

public record TopicProgressDto(
        Integer topicId,
        String topicName,
        long totalQuestions,
        long completedQuestions,
        long remainingQuestions,
        double completionPercentage
) {}
