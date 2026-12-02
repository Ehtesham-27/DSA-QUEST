package com.questdsa.service.impl;

import com.questdsa.dto.FocusSessionResponse;
import com.questdsa.dto.FocusSummaryResponse;
import com.questdsa.dto.StartFocusSessionRequest;
import com.questdsa.entity.FocusSession;
import com.questdsa.entity.Question;
import com.questdsa.entity.User;
import com.questdsa.entity.UserSettings;
import com.questdsa.exception.BadRequestException;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.FocusSessionRepository;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.UserSettingsRepository;
import com.questdsa.service.FocusService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FocusServiceImpl implements FocusService {

    private static final Logger log = LoggerFactory.getLogger(FocusServiceImpl.class);

    private final FocusSessionRepository focusSessionRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;

    public FocusServiceImpl(FocusSessionRepository focusSessionRepository,
                            QuestionRepository questionRepository,
                            UserRepository userRepository,
                            UserSettingsRepository userSettingsRepository) {
        this.focusSessionRepository = focusSessionRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
    }

    @Override
    public FocusSessionResponse startFocusSession(Long userId, StartFocusSessionRequest request) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        // Prevent multiple active sessions for one user
        List<FocusSession> activeSessions = focusSessionRepository.findActiveSessions(userId);
        if (!activeSessions.isEmpty()) {
            throw new BadRequestException("An active focus session is already in progress with ID: "
                    + activeSessions.get(0).getId());
        }

        Question question = null;
        if (request != null && request.getQuestionId() != null) {
            question = questionRepository.findById(request.getQuestionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Question not found with ID: " + request.getQuestionId()));
        }

        String sessionId = "focus-" + UUID.randomUUID().toString();
        String sessionType = (request != null && request.getSessionType() != null) ? request.getSessionType() : "solve";

        FocusSession session = new FocusSession(
                sessionId,
                user,
                question,
                Instant.now(),
                sessionType
        );

        FocusSession saved = focusSessionRepository.save(session);
        log.info("Started focus session {} for user {}", sessionId, userId);
        return mapToResponse(saved);
    }

    @Override
    public FocusSessionResponse finishFocusSession(Long userId, String id) {
        FocusSession session = focusSessionRepository.findByIdAndUserIdWithQuestion(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Focus session not found with ID: " + id));

        // Prevent a session from being finished more than once
        if (session.getEndedAt() != null || session.isCompleted()) {
            throw new BadRequestException("Focus session is already finished");
        }

        Instant endedAt = Instant.now();
        long duration = Math.max(0, Duration.between(session.getStartedAt(), endedAt).getSeconds());

        session.setEndedAt(endedAt);
        session.setDurationSeconds((int) duration);
        session.setCompleted(true);

        FocusSession saved = focusSessionRepository.save(session);
        log.info("Finished focus session {} for user {}: duration={}s", id, userId, duration);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FocusSessionResponse> getFocusSessions(Long userId) {
        return focusSessionRepository.findByUserIdWithQuestion(userId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FocusSessionResponse getActiveSession(Long userId) {
        List<FocusSession> active = focusSessionRepository.findActiveSessions(userId);
        if (active.isEmpty()) {
            return null;
        }
        return mapToResponse(active.get(0));
    }

    @Override
    @Transactional(readOnly = true)
    public FocusSummaryResponse getFocusSummary(Long userId) {
        long totalSessions = focusSessionRepository.countByUserId(userId);
        long completedSessions = focusSessionRepository.countCompletedByUserId(userId);
        long totalTime = focusSessionRepository.sumCompletedDurationByUserId(userId);
        long avgDuration = completedSessions > 0 ? Math.round((double) totalTime / completedSessions) : 0;

        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        String tz = settings != null ? settings.getTimezone() : "UTC";
        ZoneId zoneId;
        try {
            zoneId = ZoneId.of(tz != null ? tz.trim() : "UTC");
        } catch (Exception e) {
            zoneId = ZoneOffset.UTC;
        }

        LocalDate today = LocalDate.now(zoneId);
        ZonedDateTime startOfToday = today.atStartOfDay(zoneId);
        Instant startInstant = startOfToday.toInstant();
        Instant endInstant = startOfToday.plusDays(1).toInstant();

        long dailyFocusTime = focusSessionRepository.sumCompletedDurationByUserIdAndDateRange(
                userId, startInstant, endInstant);

        return new FocusSummaryResponse(
                totalSessions,
                totalTime,
                completedSessions,
                avgDuration,
                dailyFocusTime
        );
    }

    private FocusSessionResponse mapToResponse(FocusSession session) {
        Question q = session.getQuestion();
        String problemName = q != null ? q.getProblem() : null;

        return new FocusSessionResponse(
                session.getId(),
                q != null ? q.getId() : null,
                problemName,
                session.getStartedAt(),
                session.getEndedAt(),
                session.getDurationSeconds(),
                session.getSessionType(),
                session.isCompleted(),
                session.getCreatedAt()
        );
    }
}
