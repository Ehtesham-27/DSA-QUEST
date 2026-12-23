import type { StreakRecord } from '../types';

function calculateCurrentStreak(history: StreakRecord[]): number {
  if (history.length === 0) return 0;

  const sorted = [...history]
    .filter(r => r.questionsCompleted > 0)
    .sort((a, b) => b.date.localeCompare(a.date));

  if (sorted.length === 0) return 0;

  let streak = 1;
  for (let i = 0; i < sorted.length - 1; i++) {
    const curr = new Date(sorted[i].date);
    const prev = new Date(sorted[i + 1].date);
    const diff = (curr.getTime() - prev.getTime()) / (1000 * 60 * 60 * 24);
    if (Math.abs(diff - 1) < 0.5) {
      streak++;
    } else {
      break;
    }
  }
  return streak;
}

export function getStreakInfo(history: StreakRecord[]) {
  const current = calculateCurrentStreak(history);

  // Calculate longest streak
  const sorted = [...history]
    .filter(r => r.questionsCompleted > 0)
    .sort((a, b) => a.date.localeCompare(b.date));

  let longest = 0;
  let tempStreak = 0;
  for (let i = 0; i < sorted.length; i++) {
    if (i === 0) {
      tempStreak = 1;
    } else {
      const curr = new Date(sorted[i].date);
      const prev = new Date(sorted[i - 1].date);
      const diff = (curr.getTime() - prev.getTime()) / (1000 * 60 * 60 * 24);
      if (Math.abs(diff - 1) < 0.5) {
        tempStreak++;
      } else {
        tempStreak = 1;
      }
    }
    longest = Math.max(longest, tempStreak);
  }

  const activeDays = sorted.length;
  const totalDays = sorted.length > 0
    ? Math.ceil((new Date().getTime() - new Date(sorted[0].date).getTime()) / (1000 * 60 * 60 * 24)) + 1
    : 0;
  const missedDays = Math.max(0, totalDays - activeDays);

  return { current, longest, activeDays, missedDays, totalDays };
}
