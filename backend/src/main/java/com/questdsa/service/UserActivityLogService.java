package com.questdsa.service;

import com.questdsa.dto.ActivityLogResponse;
import com.questdsa.entity.ActivityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserActivityLogService {

    void logActivity(Long userId, ActivityType activityType, String description, Integer questionId, String achievementId);

    Page<ActivityLogResponse> getActivityLog(Long userId, ActivityType activityType, Pageable pageable);
}
