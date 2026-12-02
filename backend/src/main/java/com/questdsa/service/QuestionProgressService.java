package com.questdsa.service;

import com.questdsa.dto.ProgressSummaryResponse;
import com.questdsa.dto.QuestionProgressResponse;
import com.questdsa.dto.UpdateQuestionProgressRequest;
import com.questdsa.entity.ProgressStatus;

import java.util.List;

public interface QuestionProgressService {
    List<QuestionProgressResponse> getUserProgress(Long userId);
    QuestionProgressResponse getQuestionProgress(Long userId, Integer questionId);
    QuestionProgressResponse updateProgress(Long userId, Integer questionId, UpdateQuestionProgressRequest request);
    QuestionProgressResponse updateStatus(Long userId, Integer questionId, ProgressStatus status);
    QuestionProgressResponse updateNotes(Long userId, Integer questionId, String notes);
    QuestionProgressResponse toggleRevision(Long userId, Integer questionId, Boolean explicitFlag);
    QuestionProgressResponse toggleReattempt(Long userId, Integer questionId, Boolean explicitFlag);
    ProgressSummaryResponse getProgressSummary(Long userId);
}
