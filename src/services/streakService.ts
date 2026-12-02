import type { StreakRecord } from '../types';

export function updateStreakHistory(
  history: StreakRecord[],
  date: string // ISO date yyyy-mm-dd
): StreakRecord[] {
  const existing = history.find(r => r.date === date);
  if (existing) {
    return history.map(r =>
      r.date === date
        ? { ...r, questionsCompleted: r.questionsCompleted + 1 }
        : r
    );
  }
  return [...history, { date, questionsCompleted: 1 }];
}

export function getStreakForDate(history: StreakRecord[], date: string): number {
  const record = history.find(r => r.date === date);
  return record ? record.questionsCompleted : 0;
}
