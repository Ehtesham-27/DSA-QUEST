import type { AppState } from '../types';
import { getDefaultState } from '../state/defaultState';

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
