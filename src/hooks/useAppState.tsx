import {
  createContext,
  useContext,
  useReducer,
  useEffect,
  useCallback,
  type ReactNode,
} from 'react';
import type { AppState, QuestionStatus } from '../types';
import { getDefaultState } from '../state/defaultState';
import { reducer, type Action } from '../state/reducer';
import { loadAppState, loadActivity, toRevision } from '../state/loadAppState';
import { useAuth } from './useAuth';
import { progressApi, toBackendStatus } from '../services/api/progressApi';
import { revisionApi } from '../services/api/revisionApi';

interface AppContextType {
  state: AppState;
  dispatch: React.Dispatch<Action>;
  updateQuestionStatus: (questionId: number, status: QuestionStatus) => Promise<void>;
  updateNotes: (questionId: number, notes: string) => Promise<void>;
  toggleRevision: (questionId: number) => Promise<void>;
  toggleReattempt: (questionId: number) => Promise<void>;
  addRevisionRecord: (questionId: number, scheduledDate: string, mistakes?: string, correctApproach?: string) => Promise<void>;
  completeRevisionRecord: (revisionId: string) => Promise<void>;
  deleteRevisionRecord: (revisionId: string) => Promise<void>;
  setActiveRoadmapState: (durationDays: number, startDate?: string) => void;
  refreshAllData: () => Promise<void>;
}

const AppContext = createContext<AppContextType | null>(null);

export function AppProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  const [state, dispatch] = useReducer(reducer, undefined, getDefaultState);

  const fetchBackendData = useCallback(async () => {
    if (!user) {
      dispatch({ type: 'LOAD_STATE', payload: getDefaultState() });
      return;
    }

    try {
      const loadedState = await loadAppState(user);
      dispatch({ type: 'LOAD_STATE', payload: loadedState });
    } catch (err) {
      console.error('Failed to load state from backend:', err);
    }
  }, [user]);

  // Load backend state whenever active user changes
  useEffect(() => {
    fetchBackendData();
  }, [fetchBackendData]);

  // Refresh gamification & activity state silently
  const refreshGamification = useCallback(async () => {
    try {
      const { achievements, streakHistory, activityLog } = await loadActivity();
      if (achievements.length) dispatch({ type: 'UPDATE_ACHIEVEMENTS', payload: achievements });
      if (streakHistory.length) dispatch({ type: 'UPDATE_STREAK', payload: streakHistory });
      for (const entry of activityLog) {
        dispatch({ type: 'ADD_ACTIVITY', payload: entry });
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

      dispatch({ type: 'ADD_REVISION', payload: toRevision(res) });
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
      dispatch({ type: 'UPDATE_REVISION', payload: toRevision({ ...res, status: 'COMPLETED' }) });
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
        updateQuestionStatus,
        updateNotes,
        toggleRevision,
        toggleReattempt,
        addRevisionRecord,
        completeRevisionRecord,
        deleteRevisionRecord,
        setActiveRoadmapState,
        refreshAllData: fetchBackendData,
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
