import type { AppState, XPTransaction } from '../types';
import { ACHIEVEMENT_DEFINITIONS } from '../types';
import { INITIAL_QUESTIONS, INITIAL_ROADMAP, INITIAL_PATTERNS } from '../data/initialData';
import { generateChallengeAssignments } from '../services/challengeService';
import { getXPForDifficulty } from '../services/xpService';

export function getDefaultState(): AppState {
  const today = new Date().toISOString().split('T')[0];
  const assignments = generateChallengeAssignments(INITIAL_QUESTIONS);

  // Generate initial XP for questions marked Done in DSA Sheet
  const initialXP: XPTransaction[] = [];
  INITIAL_QUESTIONS.filter(q => q.status === 'Done').forEach(q => {
    const amount = getXPForDifficulty(q.difficulty);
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
    questions: structuredClone(INITIAL_QUESTIONS),
    roadmap: structuredClone(INITIAL_ROADMAP),
    patterns: structuredClone(INITIAL_PATTERNS),
    challenge: {
      startDate: today,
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
      { date: today, questionsCompleted: initialXP.length }
    ],
    revisions: [],
    activityLog: [
      {
        id: 'act-init',
        type: 'status-change',
        description: `Loaded ${INITIAL_QUESTIONS.length} questions from DSA Sheet with ${initialXP.length} solved questions.`,
        timestamp: new Date().toISOString(),
      }
    ],
    settings: {
      challengeStartDate: today,
      theme: 'light',
      soundEffects: true,
      reducedMotion: false,
      notifications: true,
    },
    isImported: true,
  };
}
