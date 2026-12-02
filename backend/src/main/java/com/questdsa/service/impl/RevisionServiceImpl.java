package com.questdsa.service.impl;

import com.questdsa.dto.CreateRevisionRequest;
import com.questdsa.dto.RevisionResponse;
import com.questdsa.dto.UpdateRevisionRequest;
import com.questdsa.entity.*;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.*;
import com.questdsa.service.RevisionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class RevisionServiceImpl implements RevisionService {

    private static final Logger log = LoggerFactory.getLogger(RevisionServiceImpl.class);

    private final RevisionRecordRepository revisionRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final com.questdsa.service.GamificationService gamificationService;

    public RevisionServiceImpl(RevisionRecordRepository revisionRepository,
                               QuestionRepository questionRepository,
                               UserRepository userRepository,
                               UserSettingsRepository userSettingsRepository,
                               UserQuestionProgressRepository progressRepository,
                               @org.springframework.context.annotation.Lazy com.questdsa.service.GamificationService gamificationService) {
        this.revisionRepository = revisionRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.progressRepository = progressRepository;
        this.gamificationService = gamificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RevisionResponse> getRevisions(Long userId, RevisionStatus status, LocalDate scheduledDate) {
        List<RevisionRecord> records;
        if (status != null && scheduledDate != null) {
            records = revisionRepository.findByUserIdAndStatusAndScheduledDateWithQuestion(userId, status, scheduledDate);
        } else if (status != null) {
            records = revisionRepository.findByUserIdAndStatusWithQuestion(userId, status);
        } else if (scheduledDate != null) {
            records = revisionRepository.findByUserIdAndScheduledDateWithQuestion(userId, scheduledDate);
        } else {
            records = revisionRepository.findByUserIdWithQuestion(userId);
        }

        return records.stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RevisionResponse> getTodayRevisions(Long userId) {
        LocalDate today = getUserToday(userId);
        return revisionRepository.findByUserIdAndScheduledDateWithQuestion(userId, today).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RevisionResponse> getUpcomingRevisions(Long userId) {
        LocalDate today = getUserToday(userId);
        return revisionRepository.findUpcomingRevisions(userId, RevisionStatus.SCHEDULED, today).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RevisionResponse getRevisionById(Long userId, String id) {
        RevisionRecord record = revisionRepository.findByIdAndUserIdWithQuestion(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Revision record not found with ID: " + id));
        return mapToResponse(record);
    }

    @Override
    public RevisionResponse createRevision(Long userId, CreateRevisionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        Question question = questionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with ID: " + request.getQuestionId()));

        String revisionId = "rev-" + question.getId() + "-" + UUID.randomUUID().toString().substring(0, 8);
        RevisionStatus initialStatus = request.getScheduledDate() != null
                ? RevisionStatus.SCHEDULED
                : RevisionStatus.TO_REVISE;

        RevisionRecord record = new RevisionRecord(
                revisionId,
                user,
                question,
                initialStatus,
                request.getScheduledDate()
        );

        record.setMistakes(request.getMistakes());
        record.setCorrectApproach(request.getCorrectApproach());

        RevisionRecord saved = revisionRepository.save(record);

        // Keep user_question_progress marked_for_revision in sync
        syncProgressRevisionFlag(userId, question.getId());

        log.info("Created revision {} for user {} on question {}", revisionId, userId, question.getId());
        return mapToResponse(saved);
    }

    @Override
    public RevisionResponse updateRevision(Long userId, String id, UpdateRevisionRequest request) {
        RevisionRecord record = revisionRepository.findByIdAndUserIdWithQuestion(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Revision record not found with ID: " + id));

        if (request.getScheduledDate() != null) {
            record.setScheduledDate(request.getScheduledDate());
            if (record.getStatus() == RevisionStatus.TO_REVISE && request.getStatus() == null) {
                record.setStatus(RevisionStatus.SCHEDULED);
            }
        }

        if (request.getMistakes() != null) {
            record.setMistakes(request.getMistakes());
        }

        if (request.getCorrectApproach() != null) {
            record.setCorrectApproach(request.getCorrectApproach());
        }

        if (request.getStatus() != null) {
            if (request.getStatus() == RevisionStatus.COMPLETED && record.getStatus() != RevisionStatus.COMPLETED) {
                record.setCompletedDate(Instant.now());
                record.setAttemptCount(record.getAttemptCount() + 1);
            }
            record.setStatus(request.getStatus());
        }

        if (request.getAttemptCount() != null) {
            record.setAttemptCount(Math.max(0, request.getAttemptCount()));
        }

        RevisionRecord saved = revisionRepository.save(record);
        syncProgressRevisionFlag(userId, saved.getQuestion().getId());
        log.info("Updated revision {} for user {}", id, userId);
        return mapToResponse(saved);
    }

    @Override
    public RevisionResponse completeRevision(Long userId, String id) {
        RevisionRecord record = revisionRepository.findByIdAndUserIdWithQuestion(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Revision record not found with ID: " + id));

        record.setStatus(RevisionStatus.COMPLETED);
        record.setCompletedDate(Instant.now());
        record.setAttemptCount(record.getAttemptCount() + 1);

        RevisionRecord saved = revisionRepository.save(record);
        syncProgressRevisionFlag(userId, saved.getQuestion().getId());
        if (gamificationService != null) {
            gamificationService.onRevisionCompleted(userId, id);
        }
        log.info("Completed revision {} for user {}", id, userId);
        return mapToResponse(saved);
    }

    @Override
    public void deleteRevision(Long userId, String id) {
        RevisionRecord record = revisionRepository.findByIdAndUserIdWithQuestion(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Revision record not found with ID: " + id));

        Integer questionId = record.getQuestion() != null ? record.getQuestion().getId() : null;
        revisionRepository.delete(record);
        revisionRepository.flush();

        if (questionId != null) {
            syncProgressRevisionFlag(userId, questionId);
        }
        log.info("Deleted revision {} for user {}", id, userId);
    }

    private void syncProgressRevisionFlag(Long userId, Integer questionId) {
        boolean hasActiveRevisions = revisionRepository.existsByUserIdAndQuestionIdAndStatusNot(
                userId, questionId, RevisionStatus.COMPLETED);

        progressRepository.findByUserIdAndQuestionId(userId, questionId).ifPresentOrElse(
                progress -> {
                    if (progress.isMarkedForRevision() != hasActiveRevisions) {
                        progress.setMarkedForRevision(hasActiveRevisions);
                        progressRepository.save(progress);
                        log.debug("Synced markedForRevision to {} for user {} on question {}",
                                hasActiveRevisions, userId, questionId);
                    }
                },
                () -> {
                    if (hasActiveRevisions) {
                        Question q = questionRepository.findById(questionId).orElse(null);
                        User u = userRepository.findById(userId).orElse(null);
                        if (q != null && u != null) {
                            UserQuestionProgress newProgress = new UserQuestionProgress(u, q);
                            newProgress.setMarkedForRevision(true);
                            progressRepository.save(newProgress);
                            log.debug("Created progress with markedForRevision=true for user {} on question {}",
                                    userId, questionId);
                        }
                    }
                }
        );
    }

    private LocalDate getUserToday(Long userId) {
        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        String tz = settings != null ? settings.getTimezone() : "UTC";
        ZoneId zoneId;
        try {
            zoneId = ZoneId.of(tz != null ? tz.trim() : "UTC");
        } catch (Exception e) {
            zoneId = ZoneOffset.UTC;
        }
        return LocalDate.now(zoneId);
    }

    private RevisionResponse mapToResponse(RevisionRecord r) {
        Question q = r.getQuestion();
        String problemName = q != null ? q.getProblem() : null;
        String topicName = (q != null && q.getTopic() != null) ? q.getTopic().getName() : null;
        Question.Difficulty difficulty = q != null ? q.getDifficulty() : null;

        return new RevisionResponse(
                r.getId(),
                q != null ? q.getId() : null,
                problemName,
                topicName,
                difficulty,
                r.getStatus(),
                r.getScheduledDate(),
                r.getCompletedDate(),
                r.getMistakes(),
                r.getCorrectApproach(),
                r.getAttemptCount(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}
