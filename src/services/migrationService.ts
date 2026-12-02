// ===== SAFE INDEXEDDB TO BACKEND DATA MIGRATION ENGINE =====
import { getAuthDB, getAllUsers, loadUserState, updateUserRecord } from './userDatabase';
import { verifyPassword } from './authCrypto';
import {
  authApi,
  progressApi,
  revisionApi,
  userApi,
  type BackendProgressStatus,
  type QuestionProgressResponse,
  type RevisionResponse,
} from './api';
import type { User } from '../types/auth';
import type { QuestionStatus } from '../types';

export interface MigrationSummary {
  hasLocalUsers: boolean;
  localUsers: User[];
  unmigratedUsers: User[];
}

export interface MigrationResult {
  success: boolean;
  username: string;
  questionsMigrated: number;
  revisionsMigrated: number;
  settingsMigrated: boolean;
  conflicts: string[];
  message: string;
}

function toBackendStatus(status: QuestionStatus): BackendProgressStatus {
  switch (status) {
    case 'Done': return 'DONE';
    case 'In Progress': return 'IN_PROGRESS';
    default: return 'NOT_STARTED';
  }
}

/**
 * Checks IndexedDB for existing legacy user accounts and migration status.
 */
export async function checkLocalMigrationStatus(): Promise<MigrationSummary> {
  try {
    const users = await getAllUsers();
    const unmigrated = users.filter(u => !(u as any).migratedToBackend);
    return {
      hasLocalUsers: users.length > 0,
      localUsers: users,
      unmigratedUsers: unmigrated,
    };
  } catch (err) {
    console.error('Failed to check local migration status:', err);
    return {
      hasLocalUsers: false,
      localUsers: [],
      unmigratedUsers: [],
    };
  }
}

/**
 * Safely and idempotently migrates a local user's data to the backend.
 *
 * 1. Verifies password locally against PBKDF2 hash (without exposing it to backend).
 * 2. Authenticates or registers cloud account on Spring Boot backend (BCrypt hashed).
 * 3. Keeps an immutable pre-migration backup in IndexedDB.
 * 4. Resolves conflicts comparing local progress with cloud progress.
 * 5. Migrates question progress, notes, revisions, and settings.
 * 6. Marks local record as migrated without deleting it.
 */
export async function migrateLocalUserToCloud(
  localUser: User,
  plainPassword: string
): Promise<MigrationResult> {
  const conflicts: string[] = [];
  let questionsMigrated = 0;
  let revisionsMigrated = 0;
  let settingsMigrated = false;

  // Step 1: Verify legacy password locally using PBKDF2-SHA-256
  if (localUser.passwordHash && localUser.salt) {
    const isValid = await verifyPassword(plainPassword, localUser.salt, localUser.passwordHash);
    if (!isValid) {
      throw new Error('Incorrect password for local account. Please enter the password used when creating this account.');
    }
  }

  // Step 2: Authenticate or Register with Spring Boot backend
  try {
    // Try logging in first if cloud account was already created
    await authApi.login({
      identifier: localUser.username,
      password: plainPassword,
    });
  } catch (loginErr: any) {
    // If login fails, attempt cloud registration with same credentials
    try {
      await authApi.register({
        fullName: localUser.fullName,
        username: localUser.username,
        email: localUser.email,
        password: plainPassword,
      });
    } catch (regErr: any) {
      throw new Error(
        `Failed to establish cloud account: ${regErr.message || loginErr.message || 'Authentication failed'}`
      );
    }
  }

  // Step 3: Load local state & preserve pre-migration backup in IndexedDB
  const localState = await loadUserState(String(localUser.id));
  try {
    const db = await getAuthDB();
    const backupKey = `backup_pre_migration_${localUser.id}`;
    await db.put('app-state', { ...localState, backedUpAt: new Date().toISOString() }, backupKey);
  } catch (backupErr) {
    console.warn('Could not store pre-migration backup snapshot:', backupErr);
  }

  // Step 4: Fetch existing cloud state for conflict resolution
  const [cloudProgress, cloudRevisions] = await Promise.all([
    progressApi.getAllProgress().catch(() => [] as QuestionProgressResponse[]),
    revisionApi.getRevisions({ size: 200 }).catch(() => null),
  ]);

  const cloudProgMap = new Map<number, QuestionProgressResponse>();
  if (Array.isArray(cloudProgress)) {
    cloudProgress.forEach(p => cloudProgMap.set(p.questionId, p));
  }

  // Step 5: Migrate Question Progress & Notes
  for (const q of localState.questions) {
    const hasLocalWork = q.status !== 'Not Started' || !!q.notes || q.markedForRevision || q.markedForReattempt;
    if (!hasLocalWork) continue;

    const cloudItem = cloudProgMap.get(q.id);
    const cloudStatus = cloudItem?.status || 'NOT_STARTED';

    // Conflict detection: Cloud already has DONE, but local has IN_PROGRESS
    if (cloudStatus === 'DONE' && q.status === 'In Progress') {
      conflicts.push(`Question #${q.id} ("${q.problem}"): Cloud has DONE status; preserved cloud DONE over local In Progress.`);
      continue;
    }

    // Migrate or update if local work exists and cloud is behind
    try {
      await progressApi.updateProgress(q.id, {
        status: toBackendStatus(q.status),
        notes: q.notes || cloudItem?.notes || '',
        markedForRevision: q.markedForRevision || cloudItem?.markedForRevision,
        markedForReattempt: q.markedForReattempt || cloudItem?.markedForReattempt,
      });
      questionsMigrated++;
    } catch (err: any) {
      console.warn(`Could not migrate question ${q.id}:`, err);
      conflicts.push(`Question #${q.id}: Migration error (${err.message})`);
    }
  }

  // Step 6: Migrate Revisions
  const existingCloudRevs: RevisionResponse[] = cloudRevisions?.content || [];
  const existingCloudRevQids = new Set(existingCloudRevs.map(r => r.questionId));

  for (const rev of localState.revisions) {
    if (existingCloudRevQids.has(rev.questionId)) {
      continue; // Avoid duplicate revision entries
    }

    try {
      const created = await revisionApi.createRevision({
        questionId: rev.questionId,
        scheduledDate: rev.scheduledDate || new Date().toISOString().split('T')[0],
        mistakes: rev.mistakes || '',
        correctApproach: rev.correctApproach || '',
      });

      if (rev.status === 'Completed') {
        await revisionApi.completeRevision(created.id);
      }
      revisionsMigrated++;
    } catch (revErr: any) {
      console.warn(`Could not migrate revision for question ${rev.questionId}:`, revErr);
    }
  }

  // Step 7: Migrate Settings & Profile
  try {
    await userApi.updateSettings({
      dailyGoal: localUser.dailyGoal,
      challengeStartDate: localState.challenge?.startDate || localUser.challengeStartDate || null,
      onboardingComplete: localUser.onboardingComplete,
      theme: localState.settings?.theme,
      soundEffects: localState.settings?.soundEffects,
      reducedMotion: localState.settings?.reducedMotion,
      notifications: localState.settings?.notifications,
    });
    if (localUser.avatar) {
      await userApi.updateProfile({ avatar: localUser.avatar });
    }
    settingsMigrated = true;
  } catch (setErr: any) {
    console.warn('Could not sync user settings to cloud:', setErr);
  }

  // Step 8: Mark local record as migrated (DO NOT DELETE local data)
  try {
    (localUser as any).migratedToBackend = true;
    (localUser as any).migratedAt = new Date().toISOString();
    await updateUserRecord(localUser);
  } catch (markErr) {
    console.warn('Could not mark local user as migrated:', markErr);
  }

  return {
    success: true,
    username: localUser.username,
    questionsMigrated,
    revisionsMigrated,
    settingsMigrated,
    conflicts,
    message: `Migration successful! ${questionsMigrated} questions, ${revisionsMigrated} revisions, and user preferences synchronized to QuestDSA Cloud.`,
  };
}
