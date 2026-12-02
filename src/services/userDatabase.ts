// ===== MULTI-USER ISOLATED DATABASE ENGINE =====
// Manages user accounts and cryptographically isolated per-user application states in IndexedDB.

import { openDB, type IDBPDatabase } from 'idb';
import type { User } from '../types/auth';
import type { AppState, XPTransaction } from '../types';
import { ACHIEVEMENT_DEFINITIONS } from '../types';
import { INITIAL_QUESTIONS, INITIAL_ROADMAP, INITIAL_PATTERNS } from '../data/initialData';
import { generateChallengeAssignments } from './challengeService';
import { generateSalt, hashPasswordWithPBKDF2 } from './authCrypto';

const DB_NAME = 'questdsa-db';
const DB_VERSION = 2; // Upgraded version to add 'users' store
const USERS_STORE = 'users';
const APP_STATE_STORE = 'app-state';

let dbPromise: Promise<IDBPDatabase> | null = null;

export function getAuthDB(): Promise<IDBPDatabase> {
  if (!dbPromise) {
    dbPromise = openDB(DB_NAME, DB_VERSION, {
      upgrade(db) {
        if (!db.objectStoreNames.contains(APP_STATE_STORE)) {
          db.createObjectStore(APP_STATE_STORE);
        }
        if (!db.objectStoreNames.contains(USERS_STORE)) {
          const userStore = db.createObjectStore(USERS_STORE, { keyPath: 'id' });
          userStore.createIndex('username', 'username', { unique: true });
          userStore.createIndex('email', 'email', { unique: true });
        }
      },
    });
  }
  return dbPromise;
}

/**
 * Creates a fresh default state seeded with all 180 questions from DSA_Sheet.xlsx.
 * Every user receives an independent, isolated copy.
 */
export function createInitialUserState(startDate?: string, dailyGoal: number = 6): AppState {
  const assignments = generateChallengeAssignments(INITIAL_QUESTIONS);

  // Generate initial XP for questions marked Done in the authentic DSA sheet
  const initialXP: XPTransaction[] = [];
  INITIAL_QUESTIONS.filter(q => q.status === 'Done').forEach(q => {
    const amount = q.difficulty === 'Easy' ? 10 : q.difficulty === 'Medium' ? 20 : 30;
    initialXP.push({
      id: `xp-init-${q.id}-${Date.now()}`,
      type: 'question',
      amount,
      description: `Completed question #${q.id} (${q.difficulty})`,
      timestamp: '2026-11-28T00:00:00.000Z',
      questionId: q.id,
    });
  });

  const hasDone = INITIAL_QUESTIONS.some(q => q.status === 'Done');
  const chosenDate = startDate || new Date().toISOString().split('T')[0];

  return {
    questions: INITIAL_QUESTIONS.map(q => ({ ...q })),
    roadmap: INITIAL_ROADMAP.map(r => ({ ...r })),
    patterns: INITIAL_PATTERNS.map(p => ({ ...p })),
    challenge: {
      startDate: chosenDate,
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
      { date: chosenDate, questionsCompleted: 14 }
    ],
    revisions: [],
    activityLog: [
      {
        id: `act-init-${Date.now()}`,
        type: 'status-change',
        description: `Account initialized with 180 questions from DSA Sheet. Daily goal: ${dailyGoal} questions.`,
        timestamp: new Date().toISOString(),
      }
    ],
    settings: {
      challengeStartDate: chosenDate,
      theme: 'light',
      soundEffects: true,
      reducedMotion: false,
      notifications: true,
    },
    isImported: true,
  };
}

/**
 * Loads the user's isolated application state from IndexedDB.
 */
export async function loadUserState(userId: string): Promise<AppState> {
  try {
    const db = await getAuthDB();
    const key = `user_${userId}`;
    const state = await db.get(APP_STATE_STORE, key);
    if (state && Array.isArray(state.questions) && state.questions.length > 0) {
      return state;
    }
    // If no existing state, create and save a fresh isolated state
    const newState = createInitialUserState();
    await saveUserState(userId, newState);
    return newState;
  } catch (err) {
    console.error(`Failed to load isolated state for user ${userId}:`, err);
    return createInitialUserState();
  }
}

/**
 * Saves a user's isolated application state into IndexedDB.
 */
export async function saveUserState(userId: string, state: AppState): Promise<void> {
  try {
    const db = await getAuthDB();
    const key = `user_${userId}`;
    await db.put(APP_STATE_STORE, state, key);
  } catch (err) {
    console.error(`Failed to save isolated state for user ${userId}:`, err);
  }
}

/**
 * Deletes a user's isolated application state from IndexedDB.
 */
export async function clearUserState(userId: string): Promise<void> {
  try {
    const db = await getAuthDB();
    const key = `user_${userId}`;
    await db.delete(APP_STATE_STORE, key);
  } catch (err) {
    console.error(`Failed to clear state for user ${userId}:`, err);
  }
}

/**
 * Retrieves all registered users.
 */
export async function getAllUsers(): Promise<User[]> {
  try {
    const db = await getAuthDB();
    return await db.getAll(USERS_STORE);
  } catch (err) {
    console.error('Failed to get users:', err);
    return [];
  }
}

/**
 * Finds a user by username or email (case-insensitive).
 */
export async function findUserByUsernameOrEmail(identifier: string): Promise<User | null> {
  const users = await getAllUsers();
  const lower = identifier.trim().toLowerCase();
  return users.find(u => u.username.toLowerCase() === lower || u.email.toLowerCase() === lower) || null;
}

/**
 * Registers a new user with PBKDF2-SHA256 salted password hashing.
 * Seeds their private isolated application state.
 */
export async function registerUser(params: {
  fullName: string;
  username: string;
  email: string;
  password: string;
  avatar?: string;
}): Promise<User> {
  const { fullName, username, email, password, avatar = 'warrior' } = params;

  // Verify uniqueness (case-insensitive)
  const existingUsername = await findUserByUsernameOrEmail(username);
  if (existingUsername) {
    throw new Error('This username is already taken. Please choose another.');
  }

  const existingEmail = await findUserByUsernameOrEmail(email);
  if (existingEmail) {
    throw new Error('An account with this email already exists. Please log in.');
  }

  // Generate 16-byte cryptographically secure random salt
  const salt = generateSalt();

  // Compute PBKDF2 hash with 100,000 iterations
  const passwordHash = await hashPasswordWithPBKDF2(password, salt);

  const newUser: User = {
    id: `usr_${Date.now()}_${Math.random().toString(36).substring(2, 9)}`,
    fullName: fullName.trim(),
    username: username.trim(),
    email: email.trim().toLowerCase(),
    passwordHash,
    salt,
    avatar,
    dailyGoal: 6,
    createdAt: new Date().toISOString(),
    onboardingComplete: false,
  };

  const db = await getAuthDB();
  await db.put(USERS_STORE, newUser);

  // Seed user's isolated application state
  const userInitialState = createInitialUserState();
  await saveUserState(String(newUser.id), userInitialState);

  return newUser;
}

/**
 * Updates a user profile in the database.
 */
export async function updateUserRecord(user: User): Promise<void> {
  const db = await getAuthDB();
  await db.put(USERS_STORE, user);
}

/**
 * Resets a user's password with a fresh salt and new PBKDF2 hash.
 */
export async function resetPasswordForUser(userId: string, newPassword: string): Promise<void> {
  const db = await getAuthDB();
  const user: User | undefined = await db.get(USERS_STORE, userId);
  if (!user) {
    throw new Error('User not found.');
  }

  const salt = generateSalt();
  const passwordHash = await hashPasswordWithPBKDF2(newPassword, salt);
  user.salt = salt;
  user.passwordHash = passwordHash;

  await db.put(USERS_STORE, user);
}
