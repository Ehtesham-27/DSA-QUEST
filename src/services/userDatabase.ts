import { openDB, type IDBPDatabase } from 'idb';
import type { User } from '../types/auth';
import type { AppState } from '../types';
import { getDefaultState } from '../state/defaultState';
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

// Reset only the legacy shared state. Per-user records are used for migration.
export async function clearState(): Promise<void> {
  try {
    const db = await getAuthDB();
    await db.delete(APP_STATE_STORE, 'main');
  } catch (e) {
    console.error('Failed to clear state:', e);
  }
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
    const newState = getDefaultState();
    await saveUserState(userId, newState);
    return newState;
  } catch (err) {
    console.error(`Failed to load isolated state for user ${userId}:`, err);
    return getDefaultState();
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
