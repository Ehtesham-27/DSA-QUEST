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

export function awardQuestionXP(
  questionId: number,
  difficulty: string,
  existingTransactions: XPTransaction[]
): XPTransaction | null {
  // Prevent duplicate awards
  const already = existingTransactions.find(
    t => t.type === 'question' && t.questionId === questionId
  );
  if (already) return null;

  const amount = getXPForDifficulty(difficulty);
  return {
    id: `xp-q-${questionId}-${Date.now()}`,
    type: 'question',
    amount,
    description: `Completed question #${questionId} (${difficulty})`,
    timestamp: new Date().toISOString(),
    questionId,
  };
}

export function awardDailyBonusXP(
  day: number,
  existingTransactions: XPTransaction[]
): XPTransaction | null {
  const already = existingTransactions.find(
    t => t.type === 'daily-bonus' && t.day === day
  );
  if (already) return null;

  return {
    id: `xp-daily-${day}-${Date.now()}`,
    type: 'daily-bonus',
    amount: XP_REWARDS.dailyBonus,
    description: `Completed all Day ${day} missions!`,
    timestamp: new Date().toISOString(),
    day,
  };
}

export function awardStreakBonusXP(
  streakDays: number,
  existingTransactions: XPTransaction[]
): XPTransaction | null {
  if (streakDays < 7) return null;
  const id = `xp-streak-${streakDays}`;
  const already = existingTransactions.find(t => t.id === id);
  if (already) return null;

  return {
    id,
    type: 'streak-bonus',
    amount: XP_REWARDS.weekStreak,
    description: `${streakDays}-day streak bonus!`,
    timestamp: new Date().toISOString(),
  };
}

export function awardMilestoneXP(
  solvedCount: number,
  totalCount: number,
  existingTransactions: XPTransaction[]
): XPTransaction | null {
  if (solvedCount === 90) {
    const id = 'xp-milestone-halfway';
    if (existingTransactions.find(t => t.id === id)) return null;
    return {
      id,
      type: 'milestone',
      amount: XP_REWARDS.halfwayMilestone,
      description: 'Halfway milestone reached! 90 questions completed!',
      timestamp: new Date().toISOString(),
    };
  }
  if (solvedCount === totalCount && totalCount === 180) {
    const id = 'xp-milestone-complete';
    if (existingTransactions.find(t => t.id === id)) return null;
    return {
      id,
      type: 'milestone',
      amount: XP_REWARDS.completionBonus,
      description: 'All 180 questions completed! DSA Master!',
      timestamp: new Date().toISOString(),
    };
  }
  return null;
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
