package com.questdsa.service;

import com.questdsa.dto.*;
import com.questdsa.entity.XpTransaction;
import com.questdsa.entity.XpTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface GamificationService {

    XpResponse getXp(Long userId);

    Page<XpTransactionResponse> getXpHistory(Long userId, XpTransactionType type, Pageable pageable);

    XpSummaryResponse getXpSummary(Long userId);

    XpTransaction awardXp(Long userId, XpTransactionType type, int amount, String description,
                          Integer questionId, Integer challengeDay, String dedupKey);

    List<AchievementResponse> getAchievements(Long userId);

    List<AchievementResponse> getUnlockedAchievements(Long userId);

    List<AchievementResponse> getLockedAchievements(Long userId);

    AchievementSummaryResponse getAchievementSummary(Long userId);

    List<AchievementResponse> checkAndUnlockAchievements(Long userId);

    StreakResponse getStreak(Long userId);

    List<StreakHistoryItemResponse> getStreakHistory(Long userId);

    void onQuestionCompleted(Long userId, Integer questionId);

    void onRevisionCompleted(Long userId, String revisionId);
}
