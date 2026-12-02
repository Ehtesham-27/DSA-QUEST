import type { Achievement, AchievementId, Question, XPTransaction, RevisionRecord, StreakRecord } from '../types';

export function checkAchievements(
  achievements: Achievement[],
  questions: Question[],
  xpTransactions: XPTransaction[],
  revisions: RevisionRecord[],
  streakHistory: StreakRecord[],
): { updated: Achievement[]; newlyUnlocked: Achievement[] } {
  const now = new Date().toISOString();
  const solved = questions.filter(q => q.status === 'Done');
  const updated = achievements.map(a => ({ ...a }));
  const newlyUnlocked: Achievement[] = [];

  function tryUnlock(id: AchievementId, condition: boolean) {
    const a = updated.find(x => x.id === id);
    if (a && !a.unlocked && condition) {
      a.unlocked = true;
      a.unlockedAt = now;
      newlyUnlocked.push(a);
    }
  }

  // First Blood
  tryUnlock('first-blood', solved.length >= 1);

  // Perfect Day - check if any daily-bonus XP was ever awarded
  tryUnlock('perfect-day', xpTransactions.some(t => t.type === 'daily-bonus'));

  // Seven-Day Warrior
  const currentStreak = calculateCurrentStreak(streakHistory);
  tryUnlock('seven-day-warrior', currentStreak >= 7);

  // Speed Runner - this is tracked externally when daily target is completed
  tryUnlock('speed-runner', xpTransactions.some(t => t.type === 'daily-bonus'));

  // Hard Mode - 5 hard questions
  const hardDone = solved.filter(q => q.difficulty === 'Hard').length;
  tryUnlock('hard-mode', hardDone >= 5);

  // Array Conqueror
  const arrayQuestions = questions.filter(q => q.topic === 'Arrays');
  const arrayDone = arrayQuestions.filter(q => q.status === 'Done').length;
  tryUnlock('array-conqueror', arrayQuestions.length > 0 && arrayDone === arrayQuestions.length);

  // Halfway Hero
  tryUnlock('halfway-hero', solved.length >= 90);

  // Revision Champion
  const completedRevisions = revisions.filter(r => r.status === 'Completed').length;
  tryUnlock('revision-champion', completedRevisions >= 20);

  // DSA Master
  tryUnlock('dsa-master', solved.length >= 180);

  return { updated, newlyUnlocked };
}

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
