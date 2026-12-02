package com.questdsa.service;

import com.questdsa.dto.*;

import java.util.List;

public interface RoadmapService {

    RoadmapOverviewResponse createRoadmap(Long userId, CreateRoadmapRequest request);

    RoadmapOverviewResponse getActiveRoadmap(Long userId);

    List<RoadmapDayResponse> getRoadmapDays(Long userId, Long roadmapId);

    RoadmapDayResponse getRoadmapDay(Long userId, Long roadmapId, int dayNumber);

    RoadmapDayResponse getTodayRoadmap(Long userId);

    RoadmapPreviewResponse previewSchedule(CreateRoadmapRequest request);

    ReplanProposalResponse getReplanProposal(Long userId, Long roadmapId);

    RoadmapOverviewResponse acceptReplan(Long userId, Long roadmapId, AcceptReplanRequest request);

    RoadmapOverviewResponse includeNewCatalogQuestions(Long userId, Long roadmapId);

    RoadmapOverviewResponse pauseRoadmap(Long userId, Long roadmapId);

    RoadmapOverviewResponse resumeRoadmap(Long userId, Long roadmapId);
}
