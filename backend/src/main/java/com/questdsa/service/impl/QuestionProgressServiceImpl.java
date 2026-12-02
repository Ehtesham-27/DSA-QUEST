package com.questdsa.service.impl;

import com.questdsa.dto.ProgressSummaryResponse;
import com.questdsa.dto.QuestionProgressResponse;
import com.questdsa.dto.UpdateQuestionProgressRequest;
import com.questdsa.entity.ProgressStatus;
import com.questdsa.entity.Question;
import com.questdsa.entity.User;
import com.questdsa.entity.UserQuestionProgress;
import com.questdsa.entity.UserSettings;
import com.questdsa.exception.BadRequestException;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.UserQuestionProgressRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.UserSettingsRepository;
import com.questdsa.service.QuestionProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class QuestionProgressServiceImpl implements QuestionProgressService {

    private static final Logger log = LoggerFactory.getLogger(QuestionProgressServiceImpl.class);

    private final UserQuestionProgressRepository progressRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final com.questdsa.service.DailyActivityService dailyActivityService;
    private final com.questdsa.service.GamificationService gamificationService;

    public QuestionProgressServiceImpl(UserQuestionProgressRepository progressRepository,
                                        QuestionRepository questionRepository,
                                        UserRepository userRepository,
                                        UserSettingsRepository userSettingsRepository,
                                        com.questdsa.service.DailyActivityService dailyActivityService,
                                        @org.springframework.context.annotation.Lazy com.questdsa.service.GamificationService gamificationService) {
        this.progressRepository = progressRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.dailyActivityService = dailyActivityService;
        this.gamificationService = gamificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionProgressResponse> getUserProgress(Long userId) {
        return progressRepository.findByUserIdOrderByQuestionIdAsc(userId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionProgressResponse getQuestionProgress(Long userId, Integer questionId) {
        // Validate question exists
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found with ID: " + questionId);
        }

        return progressRepository.findByUserIdAndQuestionId(userId, questionId)
                .map(this::mapToResponse)
                .orElseGet(() -> QuestionProgressResponse.defaultForQuestion(questionId));
    }

    @Override
    public QuestionProgressResponse updateProgress(Long userId, Integer questionId, UpdateQuestionProgressRequest request) {
        Question question = getQuestionOrThrow(questionId);

        // Validate values
        if (request.getAttempts() != null && request.getAttempts() < 0) {
            throw new BadRequestException("Attempts cannot be negative");
        }
        if (request.getTimeSpentSeconds() != null && request.getTimeSpentSeconds() < 0) {
            throw new BadRequestException("Time spent cannot be negative");
        }

        UserQuestionProgress progress = getOrCreateProgress(userId, question);

        // Update status & dateSolved
        ProgressStatus prevStatus = progress.getStatus();
        if (request.getStatus() != null) {
            updateStatusFields(progress, request.getStatus());
        }

        // Preserve notes when unrelated fields are updated
        if (request.getNotes() != null) {
            progress.setNotes(request.getNotes());
        }

        if (request.getAttempts() != null) {
            progress.setAttempts(request.getAttempts());
        }

        if (request.getTimeSpentSeconds() != null) {
            progress.setTimeSpentSeconds(request.getTimeSpentSeconds());
        }

        if (request.getMarkedForRevision() != null) {
            progress.setMarkedForRevision(request.getMarkedForRevision());
        }

        if (request.getMarkedForReattempt() != null) {
            progress.setMarkedForReattempt(request.getMarkedForReattempt());
        }

        UserQuestionProgress saved = progressRepository.save(progress);
        if (request.getStatus() == ProgressStatus.DONE && prevStatus != ProgressStatus.DONE) {
            if (gamificationService != null) {
                gamificationService.onQuestionCompleted(userId, questionId);
            }
        }
        log.debug("Updated progress for user {} on question {}", userId, questionId);
        return mapToResponse(saved);
    }

    @Override
    public QuestionProgressResponse updateStatus(Long userId, Integer questionId, ProgressStatus status) {
        if (status == null) {
            throw new BadRequestException("Status is required");
        }
        Question question = getQuestionOrThrow(questionId);
        UserQuestionProgress progress = getOrCreateProgress(userId, question);

        ProgressStatus prevStatus = progress.getStatus();
        updateStatusFields(progress, status);

        UserQuestionProgress saved = progressRepository.save(progress);
        if (status == ProgressStatus.DONE && prevStatus != ProgressStatus.DONE) {
            if (gamificationService != null) {
                gamificationService.onQuestionCompleted(userId, questionId);
            }
        }
        log.debug("Updated status to {} for user {} on question {}", status, userId, questionId);
        return mapToResponse(saved);
    }

    @Override
    public QuestionProgressResponse updateNotes(Long userId, Integer questionId, String notes) {
        Question question = getQuestionOrThrow(questionId);
        UserQuestionProgress progress = getOrCreateProgress(userId, question);

        progress.setNotes(notes != null ? notes : "");

        UserQuestionProgress saved = progressRepository.save(progress);
        log.debug("Updated notes for user {} on question {}", userId, questionId);
        return mapToResponse(saved);
    }

    @Override
    public QuestionProgressResponse toggleRevision(Long userId, Integer questionId, Boolean explicitFlag) {
        Question question = getQuestionOrThrow(questionId);
        UserQuestionProgress progress = getOrCreateProgress(userId, question);

        boolean newValue = explicitFlag != null ? explicitFlag : !progress.isMarkedForRevision();
        progress.setMarkedForRevision(newValue);

        UserQuestionProgress saved = progressRepository.save(progress);
        log.debug("Updated markedForRevision to {} for user {} on question {}", newValue, userId, questionId);
        return mapToResponse(saved);
    }

    @Override
    public QuestionProgressResponse toggleReattempt(Long userId, Integer questionId, Boolean explicitFlag) {
        Question question = getQuestionOrThrow(questionId);
        UserQuestionProgress progress = getOrCreateProgress(userId, question);

        boolean newValue = explicitFlag != null ? explicitFlag : !progress.isMarkedForReattempt();
        progress.setMarkedForReattempt(newValue);

        UserQuestionProgress saved = progressRepository.save(progress);
        log.debug("Updated markedForReattempt to {} for user {} on question {}", newValue, userId, questionId);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProgressSummaryResponse getProgressSummary(Long userId) {
        long totalQuestions = questionRepository.count();
        long completedQuestions = progressRepository.countByUserIdAndStatus(userId, ProgressStatus.DONE);
        long inProgressQuestions = progressRepository.countByUserIdAndStatus(userId, ProgressStatus.IN_PROGRESS);
        long notStartedQuestions = Math.max(0, totalQuestions - completedQuestions - inProgressQuestions);

        long easyCompleted = progressRepository.countByUserIdAndStatusAndDifficulty(
                userId, ProgressStatus.DONE, Question.Difficulty.Easy);
        long mediumCompleted = progressRepository.countByUserIdAndStatusAndDifficulty(
                userId, ProgressStatus.DONE, Question.Difficulty.Medium);
        long hardCompleted = progressRepository.countByUserIdAndStatusAndDifficulty(
                userId, ProgressStatus.DONE, Question.Difficulty.Hard);

        long revisionCount = progressRepository.countByUserIdAndMarkedForRevisionTrue(userId);
        long reattemptCount = progressRepository.countByUserIdAndMarkedForReattemptTrue(userId);

        double completionPercentage = totalQuestions > 0
                ? Math.round(((double) completedQuestions / totalQuestions) * 1000.0) / 10.0
                : 0.0;

        return new ProgressSummaryResponse(
                totalQuestions,
                completedQuestions,
                inProgressQuestions,
                notStartedQuestions,
                easyCompleted,
                mediumCompleted,
                hardCompleted,
                revisionCount,
                reattemptCount,
                completionPercentage
        );
    }

    private Question getQuestionOrThrow(Integer questionId) {
        return questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with ID: " + questionId));
    }

    private UserQuestionProgress getOrCreateProgress(Long userId, Question question) {
        return progressRepository.findByUserIdAndQuestionId(userId, question.getId())
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
                    return new UserQuestionProgress(user, question);
                });
    }

    private void updateStatusFields(UserQuestionProgress progress, ProgressStatus newStatus) {
        ProgressStatus prevStatus = progress.getStatus();
        LocalDate prevDateSolved = progress.getDateSolved();

        if (newStatus == ProgressStatus.DONE) {
            if (progress.getDateSolved() == null) {
                progress.setDateSolved(getUserToday(progress.getUser().getId()));
            }
            if (prevStatus != ProgressStatus.DONE) {
                dailyActivityService.recordQuestionCompleted(progress.getUser().getId(), progress.getDateSolved());
            }
        } else {
            progress.setDateSolved(null);
            if (prevStatus == ProgressStatus.DONE) {
                dailyActivityService.recordQuestionUncompleted(progress.getUser().getId(), prevDateSolved);
            }
        }
        progress.setStatus(newStatus);
    }

    private LocalDate getUserToday(Long userId) {
        UserSettings settings = userSettingsRepository.findByUserId(userId).orElse(null);
        if (settings == null || settings.getTimezone() == null || settings.getTimezone().trim().isEmpty()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.now(java.time.ZoneId.of(settings.getTimezone().trim()));
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private QuestionProgressResponse mapToResponse(UserQuestionProgress progress) {
        return new QuestionProgressResponse(
                progress.getId(),
                progress.getQuestion().getId(),
                progress.getStatus(),
                progress.getNotes(),
                progress.getAttempts(),
                progress.getTimeSpentSeconds(),
                progress.getDateSolved(),
                progress.isMarkedForRevision(),
                progress.isMarkedForReattempt(),
                progress.getCreatedAt(),
                progress.getUpdatedAt()
        );
    }
}
