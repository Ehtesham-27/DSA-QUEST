package com.questdsa.service.impl;

import com.questdsa.dto.ActivityLogResponse;
import com.questdsa.entity.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.AchievementRepository;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.UserActivityLogRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.service.UserActivityLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class UserActivityLogServiceImpl implements UserActivityLogService {

    private static final Logger log = LoggerFactory.getLogger(UserActivityLogServiceImpl.class);

    private final UserActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final AchievementRepository achievementRepository;

    public UserActivityLogServiceImpl(UserActivityLogRepository activityLogRepository,
                                      UserRepository userRepository,
                                      QuestionRepository questionRepository,
                                      AchievementRepository achievementRepository) {
        this.activityLogRepository = activityLogRepository;
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.achievementRepository = achievementRepository;
    }

    @Override
    public void logActivity(Long userId, ActivityType activityType, String description, Integer questionId, String achievementId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        Question question = null;
        if (questionId != null) {
            question = questionRepository.findById(questionId).orElse(null);
        }

        Achievement achievement = null;
        if (achievementId != null) {
            achievement = achievementRepository.findById(achievementId).orElse(null);
        }

        String id = "ual-" + UUID.randomUUID().toString();
        UserActivityLog record = new UserActivityLog(id, user, activityType, description, question, achievement);
        activityLogRepository.save(record);

        log.debug("Logged activity {} for user {}: {}", activityType, userId, description);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ActivityLogResponse> getActivityLog(Long userId, ActivityType activityType, Pageable pageable) {
        Page<UserActivityLog> page;
        if (activityType != null) {
            page = activityLogRepository.findByUserIdAndActivityTypeOrderByCreatedAtDesc(userId, activityType, pageable);
        } else {
            page = activityLogRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }

        return page.map(l -> new ActivityLogResponse(
                l.getId(),
                l.getActivityType().getValue(),
                l.getDescription(),
                l.getQuestion() != null ? l.getQuestion().getId() : null,
                l.getAchievement() != null ? l.getAchievement().getId() : null,
                l.getCreatedAt()
        ));
    }
}
