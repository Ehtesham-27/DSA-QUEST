// ===== IndexedDB Service using idb =====
import { openDB, type IDBPDatabase } from 'idb';
import type { AppState, XPTransaction } from '../types';
import { ACHIEVEMENT_DEFINITIONS } from '../types';
import { INITIAL_QUESTIONS, INITIAL_ROADMAP, INITIAL_PATTERNS } from '../data/initialData';
import { generateChallengeAssignments } from './challengeService';

const DB_NAME = 'questdsa-db';
const DB_VERSION = 1;
const STORE_NAME = 'app-state';
const STATE_KEY = 'main';

let dbPromise: Promise<IDBPDatabase> | null = null;

function getDB() {
  if (!dbPromise) {
    dbPromise = openDB(DB_NAME, DB_VERSION, {
      upgrade(db) {
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME);
        }
      },
    });
  }
  return dbPromise;
}

export function getDefaultState(): AppState {
  // Pre-generate assignments for the 180 questions across 30 days
  const assignments = generateChallengeAssignments(INITIAL_QUESTIONS);

  // Generate initial XP for questions marked Done in DSA Sheet
  const initialXP: XPTransaction[] = [];
  INITIAL_QUESTIONS.filter(q => q.status === 'Done').forEach(q => {
    const amount = q.difficulty === 'Easy' ? 10 : q.difficulty === 'Medium' ? 20 : 30;
    initialXP.push({
      id: `xp-init-${q.id}`,
      type: 'question',
      amount,
      description: `Completed question #${q.id} (${q.difficulty})`,
      timestamp: '2026-11-28T00:00:00.000Z',
      questionId: q.id,
    });
  });

  const hasDone = INITIAL_QUESTIONS.some(q => q.status === 'Done');

  return {
    questions: INITIAL_QUESTIONS,
    roadmap: INITIAL_ROADMAP,
    patterns: INITIAL_PATTERNS,
    challenge: {
      startDate: new Date().toISOString().split('T')[0],
      assignments,
      totalDays: 30,
    },
    xpTransactions: initialXP,
    achievements: ACHIEVEMENT_DEFINITIONS.map(a => ({
      ...a,
      unlocked: a.id === 'first-blood' && hasDone,
      unlockedAt: a.id === 'first-blood' && hasDone ? '2026-11-28T00:00:00.000Z' : null,
    })),
    streakHistory: [
      { date: new Date().toISOString().split('T')[0], questionsCompleted: 14 }
    ],
    revisions: [],
    activityLog: [
      {
        id: 'act-init',
        type: 'status-change',
        description: 'Loaded 180 questions from DSA Sheet with 14 solved questions.',
        timestamp: new Date().toISOString(),
      }
    ],
    settings: {
      challengeStartDate: new Date().toISOString().split('T')[0],
      theme: 'light',
      soundEffects: true,
      reducedMotion: false,
      notifications: true,
    },
    isImported: true,
  };
}

export async function loadState(): Promise<AppState> {
  try {
    const db = await getDB();
    const state = await db.get(STORE_NAME, STATE_KEY);
    if (state && state.questions && state.questions.length > 0) {
      const defaults = getDefaultState();
      return { ...defaults, ...state, isImported: true };
    }
    const defaultState = getDefaultState();
    await saveState(defaultState);
    return defaultState;
  } catch (e) {
    console.error('Failed to load state from IndexedDB:', e);
    return getDefaultState();
  }
}

export async function saveState(state: AppState): Promise<void> {
  try {
    const db = await getDB();
    await db.put(STORE_NAME, state, STATE_KEY);
  } catch (e) {
    console.error('Failed to save state to IndexedDB:', e);
  }
}

export async function clearState(): Promise<void> {
  try {
    const db = await getDB();
    await db.delete(STORE_NAME, STATE_KEY);
  } catch (e) {
    console.error('Failed to clear state:', e);
  }
}

export function exportBackupJSON(state: AppState): string {
  return JSON.stringify(state, null, 2);
}

export function importBackupJSON(json: string): AppState | null {
  try {
    const parsed = JSON.parse(json);
    if (parsed && Array.isArray(parsed.questions) && parsed.questions.length > 0) {
      const defaults = getDefaultState();
      return { ...defaults, ...parsed };
    }
    return null;
  } catch {
    return null;
  }
}
