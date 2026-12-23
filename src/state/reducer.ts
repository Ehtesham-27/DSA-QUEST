import type { AppState, Question, QuestionStatus, Achievement, RevisionRecord, StreakRecord, ActivityRecord, PatternEntry, UserSettings } from '../types';
import { getDefaultState } from './defaultState';
import { generateChallengeAssignments } from '../services/challengeService';

export type Action =
  | { type: 'LOAD_STATE'; payload: AppState }
  | { type: 'IMPORT_DATA'; payload: { questions: Question[]; roadmap: AppState['roadmap']; patterns: PatternEntry[] } }
  | { type: 'UPDATE_QUESTION_STATUS'; payload: { questionId: number; status: QuestionStatus } }
  | { type: 'UPDATE_QUESTION_NOTES'; payload: { questionId: number; notes: string } }
  | { type: 'TOGGLE_REVISION'; payload: { questionId: number } }
  | { type: 'TOGGLE_REATTEMPT'; payload: { questionId: number } }
  | { type: 'SET_CHALLENGE_START'; payload: string }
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

export function reducer(state: AppState, action: Action): AppState {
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
