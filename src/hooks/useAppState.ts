import { createContext, useContext } from 'react';
import type { AppState, QuestionStatus } from '../types';
import type { Action } from '../state/reducer';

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

export const AppContext = createContext<AppContextType | null>(null);

export function useApp() {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used within AppProvider');
  return ctx;
}
