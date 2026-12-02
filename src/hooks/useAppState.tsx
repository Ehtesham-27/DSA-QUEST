import {
  createContext,
  useContext,
  useReducer,
  useEffect,
  useCallback,
  useState,
  type ReactNode,
} from 'react';
import type {
  AppState,
  Question,
  QuestionStatus,
  XPTransaction,
  Achievement,
  RevisionRecord,
  StreakRecord,
  ActivityRecord,
  PatternEntry,
  UserSettings,
  DayAssignment,
} from '../types';
import { getDefaultState } from '../services/database';
import { useAuth } from './useAuth';
import { INITIAL_QUESTIONS, INITIAL_ROADMAP, INITIAL_PATTERNS } from '../data/initialData';
import { generateChallengeAssignments } from '../services/challengeService';
import {
  questionApi,
  progressApi,
  challengeApi,
  roadmapApi,
  revisionApi,
  gamificationApi,
  activityApi,
  userApi,
  type BackendProgressStatus,
  type QuestionProgressResponse,
} from '../services/api';

type Action =
  | { type: 'LOAD_STATE'; payload: AppState }
  | { type: 'IMPORT_DATA'; payload: { questions: Question[]; roadmap: AppState['roadmap']; patterns: PatternEntry[] } }
  | { type: 'UPDATE_QUESTION_STATUS'; payload: { questionId: number; status: QuestionStatus } }
  | { type: 'UPDATE_QUESTION_NOTES'; payload: { questionId: number; notes: string } }
  | { type: 'TOGGLE_REVISION'; payload: { questionId: number } }
  | { type: 'TOGGLE_REATTEMPT'; payload: { questionId: number } }
  | { type: 'SET_CHALLENGE_START'; payload: string }
  | { type: 'ADD_XP'; payload: XPTransaction }
  | { type: 'UPDATE_ACHIEVEMENTS'; payload: Achievement[] }
  | { type: 'ADD_ACTIVITY'; payload: ActivityRecord }
  | { type: 'UPDATE_STREAK'; payload: StreakRecord[] }
  | { type: 'ADD_REVISION'; payload: RevisionRecord }
  | { type: 'UPDATE_REVISION'; payload: RevisionRecord }
  | { type: 'REMOVE_REVISION'; payload: string }
  | { type: 'UPDATE_SETTINGS'; payload: Partial<UserSettings> }
  | { type: 'TOGGLE_PATTERN_FAVORITE'; payload: number }
  | { type: 'SET_ACTIVE_ROADMAP'; payload: { durationDays: number; startDate?: string } }
  | { type: 'RESET'; payload?: undefined }
  | { type: 'RESTORE_BACKUP'; payload: AppState };

function reducer(state: AppState, action: Action): AppState {
  switch (action.type) {
    case 'LOAD_STATE':
      return action.payload;

    case 'IMPORT_DATA': {
      const { questions, roadmap, patterns } = action.payload;
      const assignments = generateChallengeAssignments(questions);
      return {
        ...state,
        questions,
        roadmap,
        patterns,
        challenge: {
          ...state.challenge,
          assignments,
          totalDays: state.challenge.totalDays || 30,
        },
        isImported: true,
      };
    }

    case 'UPDATE_QUESTION_STATUS': {
      const { questionId, status } = action.payload;
      return {
        ...state,
        questions: state.questions.map(q =>
          q.id === questionId
            ? {
                ...q,
                status,
                dateSolved: status === 'Done' ? (q.dateSolved || new Date().toISOString().split('T')[0]) : q.dateSolved,
              }
            : q
        ),
      };
    }

    case 'UPDATE_QUESTION_NOTES':
      return {
        ...state,
        questions: state.questions.map(q =>
          q.id === action.payload.questionId
            ? { ...q, notes: action.payload.notes }
            : q
        ),
      };

    case 'TOGGLE_REVISION':
      return {
        ...state,
        questions: state.questions.map(q =>
          q.id === action.payload.questionId
            ? { ...q, markedForRevision: !q.markedForRevision }
            : q
        ),
      };

    case 'TOGGLE_REATTEMPT':
      return {
        ...state,
        questions: state.questions.map(q =>
          q.id === action.payload.questionId
            ? { ...q, markedForReattempt: !q.markedForReattempt }
            : q
        ),
      };

    case 'SET_CHALLENGE_START': {
      return {
        ...state,
        challenge: {
          ...state.challenge,
          startDate: action.payload,
        },
        settings: {
          ...state.settings,
          challengeStartDate: action.payload,
        },
      };
    }

    case 'SET_ACTIVE_ROADMAP': {
      const { durationDays, startDate } = action.payload;
      const effectiveStartDate = startDate || state.challenge.startDate || new Date().toISOString().split('T')[0];
      const assignments = generateChallengeAssignments(state.questions, durationDays);
      return {
        ...state,
        challenge: {
          ...state.challenge,
          totalDays: durationDays,
          startDate: effectiveStartDate,
          assignments,
        },
        settings: {
          ...state.settings,
          challengeStartDate: effectiveStartDate,
        },
      };
    }

    case 'ADD_XP':
      return {
        ...state,
        xpTransactions: [...state.xpTransactions, action.payload],
      };

    case 'UPDATE_ACHIEVEMENTS':
      return { ...state, achievements: action.payload };

    case 'ADD_ACTIVITY':
      return {
        ...state,
        activityLog: [action.payload, ...state.activityLog].slice(0, 100),
      };

    case 'UPDATE_STREAK':
      return { ...state, streakHistory: action.payload };

    case 'ADD_REVISION':
      return { ...state, revisions: [...state.revisions, action.payload] };

    case 'UPDATE_REVISION':
      return {
        ...state,
        revisions: state.revisions.map(r =>
          r.id === action.payload.id ? action.payload : r
        ),
      };

    case 'REMOVE_REVISION':
      return {
        ...state,
        revisions: state.revisions.filter(r => r.id !== action.payload),
      };

    case 'UPDATE_SETTINGS':
      return {
        ...state,
        settings: { ...state.settings, ...action.payload },
      };

    case 'TOGGLE_PATTERN_FAVORITE':
      return {
        ...state,
        patterns: state.patterns.map(p =>
          p.id === action.payload ? { ...p, isFavorite: !p.isFavorite } : p
        ),
      };

    case 'RESET':
      return getDefaultState();

    case 'RESTORE_BACKUP':
      return action.payload;

    default:
      return state;
  }
}

interface AppContextType {
  state: AppState;
  dispatch: React.Dispatch<Action>;
  completeQuestion: (questionId: number) => Promise<void>;
  updateQuestionStatus: (questionId: number, status: QuestionStatus) => Promise<void>;
  updateNotes: (questionId: number, notes: string) => Promise<void>;
  toggleRevision: (questionId: number) => Promise<void>;
  toggleReattempt: (questionId: number) => Promise<void>;
  addRevisionRecord: (questionId: number, scheduledDate: string, mistakes?: string, correctApproach?: string) => Promise<void>;
  completeRevisionRecord: (revisionId: string) => Promise<void>;
  deleteRevisionRecord: (revisionId: string) => Promise<void>;
  setActiveRoadmapState: (durationDays: number, startDate?: string) => void;
  refreshAllData: () => Promise<void>;
  isLoading: boolean;
}

const AppContext = createContext<AppContextType | null>(null);

function toBackendStatus(status: QuestionStatus): BackendProgressStatus {
  switch (status) {
    case 'Done': return 'DONE';
    case 'In Progress': return 'IN_PROGRESS';
    default: return 'NOT_STARTED';
  }
}

export function AppProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  const [state, dispatch] = useReducer(reducer, getDefaultState());
  const [isLoading, setIsLoading] = useState(true);

  const fetchBackendData = useCallback(async () => {
    if (!user) {
      dispatch({ type: 'LOAD_STATE', payload: getDefaultState() });
      setIsLoading(false);
      return;
    }

    try {
      const [
        questionsRes,
        progressRes,
        challengeDaysRes,
        revisionsRes,
        xpHistoryRes,
        achievementsRes,
        streakHistoryRes,
        activityRes,
        settingsRes,
        activeRoadmapRes,
      ] = await Promise.all([
        questionApi.getQuestions({ size: 500 }).catch(() => null),
        progressApi.getAllProgress().catch(() => []),
        challengeApi.getDays().catch(() => []),
        revisionApi.getRevisions({ size: 200 }).catch(() => null),
        gamificationApi.getXpHistory({ size: 100 }).catch(() => null),
        gamificationApi.getAchievements().catch(() => []),
        gamificationApi.getStreakHistory().catch(() => []),
        activityApi.getActivityLog(0, 50).catch(() => null),
        userApi.getSettings().catch(() => null),
        roadmapApi.getActiveRoadmap().catch(() => null),
      ]);

      const progressMap = new Map<number, QuestionProgressResponse>();
      if (Array.isArray(progressRes)) {
        progressRes.forEach(p => progressMap.set(p.questionId, p));
      }

      // Merge backend questions or default 180 questions with user progress
      const baseQuestions: Question[] = (questionsRes?.content && questionsRes.content.length > 0)
        ? questionsRes.content.map((q: any) => {
            const prog = progressMap.get(q.id);
            const status: QuestionStatus =
              prog?.status === 'DONE' ? 'Done' :
              prog?.status === 'IN_PROGRESS' ? 'In Progress' : 'Not Started';
            return {
              id: q.id,
              topic: q.topicName || q.topic || 'General',
              section: q.section || '',
              problem: q.title || q.problem || q.problemName || `Question #${q.id}`,
              difficulty: (q.difficulty || 'Easy') as 'Easy' | 'Medium' | 'Hard',
              link: q.leetcodeUrl || q.link || q.problemUrl || '',
              keyIdea: q.keyIdea || '',
              pattern: q.pattern || q.patternName || '',
              status,
              notes: prog?.notes || '',
              dateSolved: prog?.dateSolved || null,
              markedForRevision: !!prog?.markedForRevision,
              markedForReattempt: !!prog?.markedForReattempt,
            };
          })
        : INITIAL_QUESTIONS.map(q => {
            const prog = progressMap.get(q.id);
            if (prog) {
              const status: QuestionStatus =
                prog.status === 'DONE' ? 'Done' :
                prog.status === 'IN_PROGRESS' ? 'In Progress' : 'Not Started';
              return {
                ...q,
                status,
                notes: prog.notes || '',
                dateSolved: prog.dateSolved || null,
                markedForRevision: !!prog.markedForRevision,
                markedForReattempt: !!prog.markedForReattempt,
              };
            }
            return q;
          });

      // Challenge assignments — prefer active roadmap days over legacy challenge_days
      let assignments: DayAssignment[] = [];
      let totalDays = 30;
      let challengeStartDate: string | null = settingsRes?.challengeStartDate || null;

      // If active roadmap is present, prioritize its duration and start date
      if (activeRoadmapRes) {
        totalDays = activeRoadmapRes.durationDays || 30;
        challengeStartDate = activeRoadmapRes.startDate || challengeStartDate;
      }

      if (challengeDaysRes && challengeDaysRes.length > 0) {
        // Backend now bridges active roadmap into /api/challenge/days when roadmap exists
        assignments = challengeDaysRes.map(cd => ({
          day: cd.dayNumber,
          questionIds: cd.questions.map((q: any) => q.questionId),
        }));
        if (!activeRoadmapRes || challengeDaysRes.length === totalDays) {
          totalDays = challengeDaysRes.length;
        }
        if (!challengeStartDate) {
          challengeStartDate = new Date().toISOString().split('T')[0];
        }
      }

      // Guarantee assignments strictly matches totalDays and distributes all questions
      if (assignments.length !== totalDays || assignments.length === 0) {
        assignments = generateChallengeAssignments(baseQuestions, totalDays);
      }

      // Revisions
      const revisionsList: RevisionRecord[] = (revisionsRes?.content || []).map(r => ({
        id: r.id,
        questionId: r.questionId,
        status: r.status === 'COMPLETED' ? 'Completed' : 'Scheduled',
        scheduledDate: r.scheduledDate,
        completedDate: r.completedDate,
        mistakes: r.mistakes || '',
        correctApproach: r.correctApproach || '',
        attemptCount: r.attemptCount,
        createdAt: r.createdAt,
      }));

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

      // Achievements
      const achievementsList: Achievement[] = (achievementsRes || []).map(a => ({
        id: a.id as any,
        name: a.name,
        description: a.description,
        unlocked: a.unlocked,
        unlockedAt: a.unlockedAt,
      }));

      // Streak history
      const streakHistoryList: StreakRecord[] = (streakHistoryRes || []).map(s => ({
        date: s.date,
        questionsCompleted: s.questionsCompleted,
      }));

      // Activity log
      const activityList: ActivityRecord[] = (activityRes?.content || []).map(act => ({
        id: act.id,
        type: act.activityType === 'ACHIEVEMENT_UNLOCKED' ? 'achievement' :
              act.activityType === 'REVISION_COMPLETED' ? 'revision' : 'status-change',
        description: act.description,
        timestamp: act.createdAt,
      }));

      const loadedState: AppState = {
        questions: baseQuestions,
        roadmap: INITIAL_ROADMAP,
        patterns: INITIAL_PATTERNS,
        challenge: {
          startDate: challengeStartDate || settingsRes?.challengeStartDate || new Date().toISOString().split('T')[0],
          assignments,
          totalDays,
        },
        xpTransactions: xpTxns,
        achievements: achievementsList,
        streakHistory: streakHistoryList,
        revisions: revisionsList,
        activityLog: activityList,
        settings: {
          challengeStartDate: settingsRes?.challengeStartDate || user.challengeStartDate || null,
          theme: (settingsRes?.theme as 'light' | 'dark') || 'light',
          soundEffects: settingsRes?.soundEffects ?? true,
          reducedMotion: settingsRes?.reducedMotion ?? false,
          notifications: settingsRes?.notifications ?? true,
        },
        isImported: true,
      };

      dispatch({ type: 'LOAD_STATE', payload: loadedState });
    } catch (err) {
      console.error('Failed to load state from backend:', err);
    } finally {
      setIsLoading(false);
    }
  }, [user]);

  // Load backend state whenever active user changes
  useEffect(() => {
    fetchBackendData();
  }, [fetchBackendData]);

  // Refresh gamification & activity state silently
  const refreshGamification = useCallback(async () => {
    try {
      const [_xpHistory, achievements, streaks, activity] = await Promise.all([
        gamificationApi.getXpHistory({ size: 100 }).catch(() => null),
        gamificationApi.getAchievements().catch(() => []),
        gamificationApi.getStreakHistory().catch(() => []),
        activityApi.getActivityLog(0, 50).catch(() => null),
      ]);

      if (achievements && achievements.length > 0) {
        dispatch({
          type: 'UPDATE_ACHIEVEMENTS',
          payload: achievements.map(a => ({
            id: a.id as any,
            name: a.name,
            description: a.description,
            unlocked: a.unlocked,
            unlockedAt: a.unlockedAt,
          })),
        });
      }

      if (streaks && streaks.length > 0) {
        dispatch({
          type: 'UPDATE_STREAK',
          payload: streaks.map(s => ({
            date: s.date,
            questionsCompleted: s.questionsCompleted,
          })),
        });
      }

      if (activity?.content) {
        activity.content.forEach(act => {
          dispatch({
            type: 'ADD_ACTIVITY',
            payload: {
              id: act.id,
              type: act.activityType === 'ACHIEVEMENT_UNLOCKED' ? 'achievement' :
                    act.activityType === 'REVISION_COMPLETED' ? 'revision' : 'status-change',
              description: act.description,
              timestamp: act.createdAt,
            },
          });
        });
      }
    } catch {
      // Ignore background refresh errors
    }
  }, []);

  const updateQuestionStatus = useCallback(async (questionId: number, status: QuestionStatus) => {
    // 1. Optimistic update
    dispatch({ type: 'UPDATE_QUESTION_STATUS', payload: { questionId, status } });

    // 2. Authoritative backend mutation
    try {
      const backendStatus = toBackendStatus(status);
      await progressApi.updateStatus(questionId, backendStatus);
      // 3. Synchronize gamification & streak changes triggered by question completion
      await refreshGamification();
    } catch (err) {
      console.error('Failed to sync question status with backend:', err);
      // Rollback on failure
      fetchBackendData();
    }
  }, [fetchBackendData, refreshGamification]);

  const completeQuestion = useCallback(async (questionId: number) => {
    await updateQuestionStatus(questionId, 'Done');
  }, [updateQuestionStatus]);

  const updateNotes = useCallback(async (questionId: number, notes: string) => {
    dispatch({ type: 'UPDATE_QUESTION_NOTES', payload: { questionId, notes } });
    try {
      await progressApi.updateNotes(questionId, notes);
    } catch (err) {
      console.error('Failed to update notes on backend:', err);
    }
  }, []);

  const toggleRevision = useCallback(async (questionId: number) => {
    dispatch({ type: 'TOGGLE_REVISION', payload: { questionId } });
    try {
      const q = state.questions.find(x => x.id === questionId);
      const newFlag = q ? !q.markedForRevision : true;
      await progressApi.toggleRevision(questionId, newFlag);
    } catch (err) {
      console.error('Failed to toggle revision on backend:', err);
    }
  }, [state.questions]);

  const toggleReattempt = useCallback(async (questionId: number) => {
    dispatch({ type: 'TOGGLE_REATTEMPT', payload: { questionId } });
    try {
      const q = state.questions.find(x => x.id === questionId);
      const newFlag = q ? !q.markedForReattempt : true;
      await progressApi.toggleReattempt(questionId, newFlag);
    } catch (err) {
      console.error('Failed to toggle reattempt on backend:', err);
    }
  }, [state.questions]);

  const addRevisionRecord = useCallback(async (
    questionId: number,
    scheduledDate: string,
    mistakes: string = '',
    correctApproach: string = ''
  ) => {
    try {
      const res = await revisionApi.createRevision({
        questionId,
        scheduledDate,
        mistakes,
        correctApproach,
      });

      const newRecord: RevisionRecord = {
        id: res.id,
        questionId: res.questionId,
        status: res.status === 'COMPLETED' ? 'Completed' : 'Scheduled',
        scheduledDate: res.scheduledDate,
        completedDate: res.completedDate,
        mistakes: res.mistakes,
        correctApproach: res.correctApproach,
        attemptCount: res.attemptCount,
        createdAt: res.createdAt,
      };

      dispatch({ type: 'ADD_REVISION', payload: newRecord });
      // Keep question's markedForRevision flag in sync
      dispatch({ type: 'TOGGLE_REVISION', payload: { questionId } });
    } catch (err) {
      console.error('Failed to create revision on backend:', err);
      throw err;
    }
  }, []);

  const completeRevisionRecord = useCallback(async (revisionId: string) => {
    try {
      const res = await revisionApi.completeRevision(revisionId);
      const updated: RevisionRecord = {
        id: res.id,
        questionId: res.questionId,
        status: 'Completed',
        scheduledDate: res.scheduledDate,
        completedDate: res.completedDate,
        mistakes: res.mistakes,
        correctApproach: res.correctApproach,
        attemptCount: res.attemptCount,
        createdAt: res.createdAt,
      };
      dispatch({ type: 'UPDATE_REVISION', payload: updated });
      await refreshGamification();
    } catch (err) {
      console.error('Failed to complete revision on backend:', err);
      throw err;
    }
  }, [refreshGamification]);

  const deleteRevisionRecord = useCallback(async (revisionId: string) => {
    try {
      await revisionApi.deleteRevision(revisionId);
      dispatch({ type: 'REMOVE_REVISION', payload: revisionId });
    } catch (err) {
      console.error('Failed to delete revision on backend:', err);
      throw err;
    }
  }, []);

  const setActiveRoadmapState = useCallback((durationDays: number, startDate?: string) => {
    dispatch({ type: 'SET_ACTIVE_ROADMAP', payload: { durationDays, startDate } });
  }, []);

  return (
    <AppContext.Provider
      value={{
        state,
        dispatch,
        completeQuestion,
        updateQuestionStatus,
        updateNotes,
        toggleRevision,
        toggleReattempt,
        addRevisionRecord,
        completeRevisionRecord,
        deleteRevisionRecord,
        setActiveRoadmapState,
        refreshAllData: fetchBackendData,
        isLoading,
      }}
    >
      {children}
    </AppContext.Provider>
  );
}

export function useApp() {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used within AppProvider');
  return ctx;
}
