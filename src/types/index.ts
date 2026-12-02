// ===== QUESTDSA TYPE DEFINITIONS =====

export type QuestionStatus = 'Not Started' | 'In Progress' | 'Done';
export type Difficulty = 'Easy' | 'Medium' | 'Hard';
export type DayStatus = 'locked' | 'upcoming' | 'active' | 'completed' | 'missed';
export type RevisionStatus = 'To Revise' | 'Scheduled' | 'Completed';
export type AchievementId =
  | 'first-blood'
  | 'perfect-day'
  | 'seven-day-warrior'
  | 'speed-runner'
  | 'hard-mode'
  | 'array-conqueror'
  | 'halfway-hero'
  | 'revision-champion'
  | 'dsa-master';

export interface Question {
  id: number;
  topic: string;
  section: string;
  problem: string;
  difficulty: Difficulty;
  link: string; // LeetCode URL
  keyIdea: string;
  pattern?: string;
  status: QuestionStatus;
  notes: string;
  dateSolved: string | null; // ISO date string
  markedForRevision: boolean;
  markedForReattempt: boolean;
}

export interface RoadmapTopic {
  step: number;
  topic: string;
  sections: string;
  whyThisOrder: string;
}

export interface PatternEntry {
  id: number;
  topic: string;
  pattern: string;
  recognitionClues: string;
  coreIdea: string;
  typicalComplexity: string;
  isFavorite: boolean;
}

// ===== HYBRID PERSONALIZED ROADMAP TYPES =====
export interface RoadmapOverview {
  id: number;
  name: string;
  startDate: string;
  durationDays: number;
  targetEndDate: string;
  projectedFinishDate: string;
  status: 'ACTIVE' | 'PAUSED' | 'COMPLETED' | 'CANCELLED';
  scheduleVersion: number;
  totalQuestions: number;
  completedQuestions: number;
  progressPercentage: number;
  paceStatus: 'ON_TRACK' | 'AHEAD' | 'BEHIND';
  daysAheadOrBehind: number;
  dailyTarget: number;
  createdAt: string;
  updatedAt: string;
}

export interface RoadmapTask {
  id: number;
  dayNumber: number;
  questionId: number;
  problemName: string;
  topicName: string;
  patternName: string | null;
  difficulty: Difficulty;
  leetcodeUrl: string;
  completed: boolean;
  completedAt: string | null;
}

export interface RoadmapDayDetail {
  id: number;
  dayNumber: number;
  date: string;
  status: DayStatus;
  totalTasks: number;
  completedTasks: number;
  tasks: RoadmapTask[];
}

export interface ReplanProposal {
  roadmapId: number;
  statusAssessment: 'ON_TRACK' | 'BEHIND' | 'AHEAD' | 'SEVERELY_BEHIND';
  daysBehindOrAhead: number;
  recommendedAction: string;
  proposalMessage: string;
  revisedDurationDays: number;
  revisedDailyTarget: number;
}

export interface RoadmapPreviewDay {
  dayNumber: number;
  date: string;
  totalQuestions: number;
  topics: string[];
}

export interface RoadmapPreview {
  durationDays: number;
  totalQuestions: number;
  dailyAverage: number;
  topicDistribution: Record<string, number>;
  difficultyDistribution: Record<string, number>;
  schedule: RoadmapPreviewDay[];
}

export interface DayAssignment {
  day: number;
  questionIds: number[];
}

export interface ChallengeState {
  startDate: string | null; // ISO date string
  assignments: DayAssignment[];
  totalDays: number; // actual duration from active roadmap or 30 fallback
}

export interface XPTransaction {
  id: string;
  type: 'question' | 'daily-bonus' | 'streak-bonus' | 'milestone';
  amount: number;
  description: string;
  timestamp: string;
  questionId?: number;
  day?: number;
}

export interface Achievement {
  id: AchievementId;
  name: string;
  description: string;
  unlocked: boolean;
  unlockedAt: string | null;
}

export interface StreakRecord {
  date: string; // ISO date
  questionsCompleted: number;
}

export interface RevisionRecord {
  id: string;
  questionId: number;
  status: RevisionStatus;
  scheduledDate: string | null;
  completedDate: string | null;
  mistakes: string;
  correctApproach: string;
  attemptCount: number;
  createdAt: string;
}

export interface ActivityRecord {
  id: string;
  type: 'status-change' | 'achievement' | 'revision' | 'xp-award';
  description: string;
  timestamp: string;
  questionId?: number;
  achievementId?: AchievementId;
}

export interface UserSettings {
  challengeStartDate: string | null;
  theme: 'light' | 'dark';
  soundEffects: boolean;
  reducedMotion: boolean;
  notifications: boolean;
}

export interface AppState {
  questions: Question[];
  roadmap: RoadmapTopic[];
  patterns: PatternEntry[];
  challenge: ChallengeState;
  xpTransactions: XPTransaction[];
  achievements: Achievement[];
  streakHistory: StreakRecord[];
  revisions: RevisionRecord[];
  activityLog: ActivityRecord[];
  settings: UserSettings;
  isImported: boolean;
}

// XP constants
export const XP_REWARDS = {
  easy: 10,
  medium: 20,
  hard: 30,
  dailyBonus: 50,
  weekStreak: 100,
  halfwayMilestone: 200,
  completionBonus: 500,
} as const;

// Level definitions
export interface Level {
  level: number;
  name: string;
  minXP: number;
}

export const LEVELS: Level[] = [
  { level: 1, name: 'Beginner', minXP: 0 },
  { level: 2, name: 'Explorer', minXP: 200 },
  { level: 3, name: 'Problem Solver', minXP: 600 },
  { level: 4, name: 'Algorithm Hunter', minXP: 1200 },
  { level: 5, name: 'DSA Warrior', minXP: 2200 },
  { level: 6, name: 'DSA Master', minXP: 3600 },
];

export const ACHIEVEMENT_DEFINITIONS: Omit<Achievement, 'unlocked' | 'unlockedAt'>[] = [
  { id: 'first-blood', name: 'First Blood', description: 'Complete the first question.' },
  { id: 'perfect-day', name: 'Perfect Day', description: 'Complete all six questions assigned to a day.' },
  { id: 'seven-day-warrior', name: 'Seven-Day Warrior', description: 'Maintain a seven-day streak.' },
  { id: 'speed-runner', name: 'Speed Runner', description: 'Complete the daily target before the end of the day.' },
  { id: 'hard-mode', name: 'Hard Mode', description: 'Complete five Hard questions.' },
  { id: 'array-conqueror', name: 'Array Conqueror', description: 'Complete all Array questions.' },
  { id: 'halfway-hero', name: 'Halfway Hero', description: 'Complete 90 questions.' },
  { id: 'revision-champion', name: 'Revision Champion', description: 'Complete 20 revision sessions.' },
  { id: 'dsa-master', name: 'DSA Master', description: 'Complete all 180 questions.' },
];
