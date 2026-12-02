package com.questdsa.dto;

import java.util.List;

public record TopicAnalyticsResponse(
        List<TopicProgressDto> topics,
        TopicProgressDto strongestTopic,
        TopicProgressDto weakestTopic
) {}
