import type { AppState, Question, QuestionStatus, XPTransaction, Achievement, RevisionRecord, StreakRecord, ActivityRecord, DayAssignment } from '../types';
import type { User } from '../types/auth';
import { INITIAL_QUESTIONS, INITIAL_ROADMAP, INITIAL_PATTERNS } from '../data/initialData';
import { generateChallengeAssignments } from '../services/challengeService';
import { getQuestions } from '../services/api/catalogApi';
import { progressApi } from '../services/api/progressApi';
import { challengeApi } from '../services/api/challengeApi';
import { roadmapApi } from '../services/api/roadmapApi';
import { revisionApi } from '../services/api/revisionApi';
import { gamificationApi } from '../services/api/gamificationApi';
import { userApi } from '../services/api/userApi';
import type { QuestionProgressResponse, RevisionResponse, AchievementResponse, ActivityLogResponse, StreakHistoryItemResponse } from '../services/api/types';

export function toRevision(r: RevisionResponse): RevisionRecord {
  return {
    id: r.id,
    questionId: r.questionId,
    status: r.status === 'COMPLETED' ? 'Completed' : 'Scheduled',
    scheduledDate: r.scheduledDate,
    completedDate: r.completedDate,
    mistakes: r.mistakes || '',
    correctApproach: r.correctApproach || '',
    attemptCount: r.attemptCount,
    createdAt: r.createdAt,
  };
}

function toAchievement(a: AchievementResponse): Achievement {
  return {
    id: a.id as Achievement['id'],
    name: a.name,
    description: a.description,
    unlocked: a.unlocked,
    unlockedAt: a.unlockedAt,
  };
}

function toStreak(s: StreakHistoryItemResponse): StreakRecord {
  return {
    date: s.date,
    questionsCompleted: s.questionsCompleted,
  };
}

function toActivity(act: ActivityLogResponse): ActivityRecord {
  return {
    id: act.id,
    type: act.activityType === 'ACHIEVEMENT_UNLOCKED' ? 'achievement' :
          act.activityType === 'REVISION_COMPLETED' ? 'revision' : 'status-change',
    description: act.description,
    timestamp: act.createdAt,
  };
}

export async function loadActivity() {
  const [achievements, streaks, log] = await Promise.all([
    gamificationApi.getAchievements().catch(() => []),
    gamificationApi.getStreakHistory().catch(() => []),
    gamificationApi.getActivityLog().catch(() => null),
  ]);
  return {
    achievements: (achievements || []).map(toAchievement),
    streakHistory: (streaks || []).map(toStreak),
    activityLog: (log?.content || []).map(toActivity),
  };
}

function questionProgress(progress?: QuestionProgressResponse) {
  const status: QuestionStatus = progress?.status === 'DONE' ? 'Done' :
    progress?.status === 'IN_PROGRESS' ? 'In Progress' : 'Not Started';
  return {
    status,
    notes: progress?.notes || '',
    dateSolved: progress?.dateSolved || null,
    markedForRevision: !!progress?.markedForRevision,
    markedForReattempt: !!progress?.markedForReattempt,
  };
}

export async function loadAppState(user: User): Promise<AppState> {
  const [
    questionsRes,
    progressRes,
    challengeDaysRes,
    revisionsRes,
    xpHistoryRes,
    activity,
    settingsRes,
    activeRoadmapRes,
  ] = await Promise.all([
    getQuestions(500).catch(() => null),
    progressApi.getAllProgress().catch(() => []),
    challengeApi.getDays().catch(() => []),
    revisionApi.getRevisions({ size: 200 }).catch(() => null),
    gamificationApi.getXpHistory({ size: 100 }).catch(() => null),
    loadActivity(),
    userApi.getSettings().catch(() => null),
    roadmapApi.getActiveRoadmap().catch(() => null),
  ]);

  const progressMap = new Map<number, QuestionProgressResponse>();
  if (Array.isArray(progressRes)) {
    progressRes.forEach(p => progressMap.set(p.questionId, p));
  }

  const baseQuestions: Question[] = questionsRes?.content?.length
    ? questionsRes.content.map(q => ({
        id: q.id,
        topic: q.topicName || q.topic || 'General',
        section: q.section || '',
        problem: q.title || q.problem || q.problemName || `Question #${q.id}`,
        difficulty: q.difficulty || 'Easy',
        link: q.leetcodeUrl || q.link || q.problemUrl || '',
        keyIdea: q.keyIdea || '',
        pattern: q.pattern || q.patternName || '',
        ...questionProgress(progressMap.get(q.id)),
      }))
    : INITIAL_QUESTIONS.map(q => {
        const progress = progressMap.get(q.id);
        return progress ? { ...q, ...questionProgress(progress) } : q;
      });

  const days = challengeDaysRes || [];
  const totalDays = activeRoadmapRes ? activeRoadmapRes.durationDays || 30 : days.length || 30;
  const assignments: DayAssignment[] = days.length === totalDays
    ? days.map(day => ({
        day: day.dayNumber,
        questionIds: day.questions.map(q => q.questionId),
      }))
    : generateChallengeAssignments(baseQuestions, totalDays);

  // Revisions
  const revisionsList: RevisionRecord[] = (revisionsRes?.content || []).map(toRevision);

  // XP transactions
  const xpTxns: XPTransaction[] = (xpHistoryRes?.content || []).map(tx => ({
    id: tx.id,
    type: tx.type === 'ACHIEVEMENT' ? 'milestone' :
          tx.type === 'QUESTION' ? 'question' :
          tx.type === 'CHALLENGE_DAY' ? 'daily-bonus' : 'streak-bonus',
    amount: tx.amount,
    description: tx.description,
    timestamp: tx.earnedAt,
    questionId: tx.questionId ?? undefined,
    day: tx.challengeDay ?? undefined,
  }));

  return {
    questions: baseQuestions,
    roadmap: INITIAL_ROADMAP,
    patterns: INITIAL_PATTERNS,
    challenge: {
      startDate: activeRoadmapRes?.startDate || settingsRes?.challengeStartDate || new Date().toISOString().split('T')[0],
      assignments,
      totalDays,
    },
    xpTransactions: xpTxns,
    ...activity,
    revisions: revisionsList,
    settings: {
      challengeStartDate: settingsRes?.challengeStartDate || user.challengeStartDate || null,
      theme: (settingsRes?.theme as 'light' | 'dark') || 'light',
      soundEffects: settingsRes?.soundEffects ?? true,
      reducedMotion: settingsRes?.reducedMotion ?? false,
      notifications: settingsRes?.notifications ?? true,
    },
    isImported: true,
  };
}
