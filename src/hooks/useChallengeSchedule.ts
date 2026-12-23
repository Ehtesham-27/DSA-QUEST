import { useMemo } from 'react';
import type { ChallengeState, Question } from '../types';
import { getChallengeDay, generateChallengeAssignments } from '../services/challengeService';

export function useChallengeSchedule(challenge: ChallengeState, questions: Question[]) {
  const totalDays = challenge.totalDays || 30;
  const currentDay = useMemo(() => {
    const cd = getChallengeDay(challenge.startDate);
    return cd < 1 ? 1 : cd;
  }, [challenge.startDate]);

  const effectiveAssignments = useMemo(() => {
    if (challenge.assignments && challenge.assignments.length === totalDays) {
      return challenge.assignments;
    }
    return generateChallengeAssignments(questions, totalDays);
  }, [challenge.assignments, totalDays, questions]);

  return { totalDays, currentDay, effectiveAssignments };
}
