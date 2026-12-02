import type { DayAssignment, Question, DayStatus } from '../types';

export function generateChallengeAssignments(
  questions: Question[],
  totalDays: number = 30
): DayAssignment[] {
  if (totalDays < 1) totalDays = 30;
  // Distribute questions across totalDays preserving topic and difficulty order
  const difficultyOrder: Record<string, number> = { Easy: 1, Medium: 2, Hard: 3 };
  const sorted = [...questions].sort((a, b) => {
    const topicA = (a as any).topicId ?? 999;
    const topicB = (b as any).topicId ?? 999;
    if (topicA !== topicB) return topicA - topicB;
    const diffA = difficultyOrder[a.difficulty] ?? 2;
    const diffB = difficultyOrder[b.difficulty] ?? 2;
    if (diffA !== diffB) return diffA - diffB;
    return a.id - b.id;
  });

  const totalQ = sorted.length;
  const basePerDay = Math.floor(totalQ / totalDays);
  const remainder = totalQ % totalDays;
  const assignments: DayAssignment[] = [];

  let currentIndex = 0;
  for (let day = 1; day <= totalDays; day++) {
    const countForDay = basePerDay + (day <= remainder ? 1 : 0);
    const dayQuestions = sorted.slice(currentIndex, currentIndex + countForDay);
    currentIndex += countForDay;
    assignments.push({
      day,
      questionIds: dayQuestions.map(q => q.id),
    });
  }

  return assignments;
}

export function getChallengeDay(startDate: string | null): number {
  if (!startDate) return 0;
  const start = new Date(startDate);
  const now = new Date();
  start.setHours(0, 0, 0, 0);
  now.setHours(0, 0, 0, 0);
  const diff = Math.floor((now.getTime() - start.getTime()) / (1000 * 60 * 60 * 24));
  return diff + 1; // Day 1 is the start date
}

export function getDayStatus(
  dayNumber: number,
  currentDay: number,
  questionsForDay: Question[],
  startDate: string | null,
  totalDays: number = 30
): DayStatus {
  if (!startDate) return 'locked';
  if (dayNumber > totalDays) return 'locked';
  
  const allDone = questionsForDay.length > 0 && questionsForDay.every(q => q.status === 'Done');
  
  if (allDone) return 'completed';
  if (dayNumber === currentDay) return 'active';
  if (dayNumber < currentDay) {
    // Past day - check if any done
    const someDone = questionsForDay.some(q => q.status === 'Done');
    if (someDone && !allDone) return 'active'; // Can still be worked on
    return 'missed';
  }
  if (dayNumber === currentDay + 1) return 'upcoming';
  return 'locked';
}

export function getDayProgress(questions: Question[]): {
  completed: number;
  total: number;
  percentage: number;
} {
  const completed = questions.filter(q => q.status === 'Done').length;
  const total = questions.length;
  return {
    completed,
    total,
    percentage: total > 0 ? Math.round((completed / total) * 100) : 0,
  };
}
