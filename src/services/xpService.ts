import type { XPTransaction } from '../types';
import { XP_REWARDS, LEVELS } from '../types';

export function getXPForDifficulty(difficulty: string): number {
  switch (difficulty) {
    case 'Easy': return XP_REWARDS.easy;
    case 'Medium': return XP_REWARDS.medium;
    case 'Hard': return XP_REWARDS.hard;
    default: return XP_REWARDS.easy;
  }
}

export function getTotalXP(transactions: XPTransaction[]): number {
  return transactions.reduce((sum, t) => sum + t.amount, 0);
}

export function getCurrentLevel(totalXP: number) {
  let current = LEVELS[0];
  for (const level of LEVELS) {
    if (totalXP >= level.minXP) current = level;
    else break;
  }
  const nextIdx = LEVELS.findIndex(l => l.level === current.level) + 1;
  const next = nextIdx < LEVELS.length ? LEVELS[nextIdx] : null;
  const xpInLevel = totalXP - current.minXP;
  const xpForNext = next ? next.minXP - current.minXP : 0;
  const progress = next ? xpInLevel / xpForNext : 1;

  return {
    ...current,
    totalXP,
    xpInLevel,
    xpForNext,
    nextLevel: next,
    progress: Math.min(progress, 1),
  };
}
