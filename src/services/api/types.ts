// ===== QUESTDSA BACKEND API DTO TYPES =====

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
  errors?: string[];
}

export interface PageResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  isLast: boolean;
}

// Authentication
export interface RegisterRequest {
  fullName: string;
  username: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  identifier: string;
  password: string;
}

export interface GoogleAuthRequest {
  idToken: string;
  linkPassword?: string;
}

export interface UserResponse {
  id: number;
  fullName: string;
  username: string;
  email: string;
  role: string;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserResponse;
}

// User Profile & Settings
export interface UserProfileResponse {
  id: number;
  fullName: string;
  username: string;
  email: string;
  avatar: string;
  dailyGoal: number;
  timezone: string;
  createdAt: string;
}

export interface UpdateProfileRequest {
  fullName?: string;
  avatar?: string;
  dailyGoal?: number;
  timezone?: string;
}

export interface UserSettingsResponse {
  userId: number;
  theme: string;
  soundEffects: boolean;
  reducedMotion: boolean;
  notifications: boolean;
  dailyGoal: number;
  timezone: string;
  challengeStartDate: string | null;
  onboardingComplete: boolean;
}

export interface UpdateSettingsRequest {
  theme?: string;
  soundEffects?: boolean;
  reducedMotion?: boolean;
  notifications?: boolean;
  dailyGoal?: number;
  timezone?: string;
  challengeStartDate?: string | null;
  onboardingComplete?: boolean;
}

// Topics & Questions
export interface TopicResponse {
  id: number;
  name: string;
  description: string;
  displayOrder: number;
  questionCount?: number;
}

export interface QuestionResponse {
  id: number;
  title: string;
  difficulty: 'Easy' | 'Medium' | 'Hard';
  topicId: number;
  topicName: string;
  section: string;
  leetcodeUrl: string;
  pattern: string;
  keyIdea: string;
}

export interface RoadmapTopicResponse {
  id: number;
  name: string;
  description: string;
  order: number;
  totalQuestions: number;
  completedQuestions: number;
  sections: string[];
}

export interface PatternResponse {
  id: number;
  topic: string;
  pattern: string;
  recognitionClues: string;
  coreIdea: string;
  typicalComplexity: string;
}

export interface QuestionFilterParams {
  page?: number;
  size?: number;
  search?: string;
  topicId?: number;
  difficulty?: string;
  status?: string;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

// Progress
export type BackendProgressStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'DONE';

export interface QuestionProgressResponse {
  id: number;
  questionId: number;
  status: BackendProgressStatus;
  dateSolved: string | null;
  notes: string;
  attempts: number;
  timeSpentSeconds: number;
  markedForRevision: boolean;
  markedForReattempt: boolean;
  lastAttemptAt?: string | null;
}

export interface ProgressSummaryResponse {
  totalQuestions: number;
  completedQuestions: number;
  inProgressQuestions: number;
  notStartedQuestions: number;
  easyCompleted: number;
  mediumCompleted: number;
  hardCompleted: number;
  revisionCount: number;
  reattemptCount: number;
  completionPercentage: number;
}

export interface UpdateQuestionProgressRequest {
  status?: BackendProgressStatus;
  notes?: string;
  attempts?: number;
  timeSpentSeconds?: number;
  markedForRevision?: boolean;
  markedForReattempt?: boolean;
}

export interface UpdateQuestionStatusRequest {
  status: BackendProgressStatus;
}

export interface UpdateNotesRequest {
  notes: string;
}

export interface ToggleFlagRequest {
  flag?: boolean;
}

// Challenge
export interface ChallengeOverviewResponse {
  startDate: string | null;
  currentDay: number;
  dailyGoal: number;
  totalDays: number;
  completedDays: number;
  totalQuestions: number;
  completedQuestions: number;
  isStarted: boolean;
  isCompleted: boolean;
}

export interface ChallengeQuestionItem {
  id?: number;
  questionId: number;
  title?: string;
  problem?: string;
  difficulty: string;
  topicName?: string;
  topic?: string;
  link?: string;
  keyIdea?: string;
  orderInDay?: number;
  displayOrder?: number;
  status: BackendProgressStatus;
  notes?: string;
}

export interface ChallengeDayResponse {
  dayNumber: number;
  title?: string;
  description?: string;
  targetQuestionsCount?: number;
  totalQuestionsCount?: number;
  totalQuestions?: number;
  completedQuestionsCount?: number;
  completedQuestions?: number;
  status: 'locked' | 'upcoming' | 'active' | 'completed' | 'missed';
  isCompleted?: boolean;
  questions: ChallengeQuestionItem[];
}

export interface ChallengeProgressResponse {
  totalQuestions: number;
  completedQuestions: number;
  totalDays: number;
  completedDays: number;
  overallPercentage: number;
  activeDaysCount: number;
  missedDaysCount: number;
}

export interface UpdateChallengeSettingsRequest {
  challengeStartDate: string;
  dailyGoal: number;
}

// Revisions
export type BackendRevisionStatus = 'SCHEDULED' | 'COMPLETED' | 'OVERDUE';

export interface RevisionResponse {
  id: string;
  questionId: number;
  questionTitle: string;
  difficulty: string;
  topicName: string;
  status: BackendRevisionStatus;
  scheduledDate: string;
  completedDate: string | null;
  mistakes: string;
  correctApproach: string;
  attemptCount: number;
  createdAt: string;
}

export interface CreateRevisionRequest {
  questionId: number;
  scheduledDate: string;
  mistakes?: string;
  correctApproach?: string;
}

export interface UpdateRevisionRequest {
  scheduledDate?: string;
  mistakes?: string;
  correctApproach?: string;
  status?: BackendRevisionStatus;
}

export interface RevisionFilterParams {
  page?: number;
  size?: number;
  status?: string;
  topicId?: number;
}

// Focus Sessions
export interface FocusSessionResponse {
  id: string;
  questionId?: number | null;
  questionTitle?: string | null;
  sessionType: string;
  startedAt: string;
  endedAt: string | null;
  durationSeconds: number;
  completed: boolean;
}

export interface FocusSummaryResponse {
  totalFocusSessions: number;
  completedSessions: number;
  totalFocusSeconds: number;
  averageSessionSeconds: number;
}

export interface StartFocusSessionRequest {
  questionId?: number;
  sessionType?: string;
}

// Gamification
export interface XpResponse {
  totalXp: number;
  currentLevel: number;
  levelTitle: string;
  xpInCurrentLevel: number;
  xpToNextLevel: number;
  levelProgressPercentage: number;
}

export interface XpTransactionResponse {
  id: string;
  type: string;
  amount: number;
  description: string;
  earnedAt: string;
  questionId?: number | null;
  challengeDay?: number | null;
}

export interface XpSummaryResponse {
  totalXp: number;
  byType: Record<string, number>;
  todayXp: number;
}

export interface AchievementResponse {
  id: string;
  name: string;
  description: string;
  badgeIcon: string;
  colorHex: string;
  xpReward: number;
  criteria: string;
  displayOrder: number;
  unlocked: boolean;
  unlockedAt: string | null;
  current: number;
  target: number;
  progressPercentage: number;
}

export interface AchievementSummaryResponse {
  totalAchievements: number;
  unlockedCount: number;
  lockedCount: number;
  completionPercentage: number;
  totalXpFromAchievements: number;
}

export interface StreakResponse {
  currentStreak: number;
  maxStreak: number;
  lastActiveDate: string | null;
  isActiveToday: boolean;
  todayQuestionsCompleted: number;
  dailyGoal: number;
  totalActiveDays: number;
}

export interface StreakHistoryItemResponse {
  date: string;
  questionsCompleted: number;
  xpEarned: number;
}

// Analytics
export interface AnalyticsOverviewResponse {
  totalQuestionsSolved: number;
  totalQuestionsCatalog: number;
  completionPercentage: number;
  totalXp: number;
  currentLevel: number;
  levelTitle: string;
  currentStreak: number;
  maxStreak: number;
  totalFocusDurationSeconds: number;
  completedRevisions: number;
}

export interface DailyAnalyticsResponse {
  date: string;
  questionsCompleted: number;
  xpEarned: number;
  focusDurationSeconds: number;
}

export interface WeeklyAnalyticsResponse {
  weekStartDate: string;
  weekEndDate: string;
  questionsCompleted: number;
  xpEarned: number;
  focusDurationSeconds: number;
}

export interface MonthlyAnalyticsResponse {
  yearMonth: string;
  questionsCompleted: number;
  xpEarned: number;
  focusDurationSeconds: number;
}

export interface DifficultyProgressDto {
  difficulty: 'Easy' | 'Medium' | 'Hard';
  totalQuestions: number;
  completedQuestions: number;
  remainingQuestions: number;
  completionPercentage: number;
}

export interface DifficultyAnalyticsResponse {
  breakdown: DifficultyProgressDto[];
}

export interface TopicProgressDto {
  topicId: number;
  topicName: string;
  totalQuestions: number;
  completedQuestions: number;
  remainingQuestions: number;
  completionPercentage: number;
}

export interface TopicAnalyticsResponse {
  topics: TopicProgressDto[];
  strongestTopic: TopicProgressDto | null;
  weakestTopic: TopicProgressDto | null;
}

export interface DailyFocusDto {
  date: string;
  sessionCount: number;
  totalDurationSeconds: number;
}

export interface FocusAnalyticsResponse {
  totalSessions: number;
  totalDurationSeconds: number;
  averageDurationSeconds: number;
  dailyFocusTrends: DailyFocusDto[];
}

// Activity Log
export interface ActivityLogResponse {
  id: string;
  activityType: string;
  description: string;
  entityId?: string | null;
  entityType?: string | null;
  createdAt: string;
}

// ===== HYBRID PERSONALIZED ROADMAP & PATTERNS =====
export interface CreateRoadmapRequest {
  name?: string;
  durationDays: number;
  startDate?: string;
}

export interface AcceptReplanRequest {
  extendDays?: number;
  compressDays?: number;
  revisedDailyTarget?: number;
  reason?: string;
}

export interface RoadmapOverviewResponse {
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
  paceVariance?: number;
  daysAheadOrBehind: number;
  dailyTarget: number;
  todayPlannedCount?: number;
  createdAt: string;
  updatedAt: string;
}

export interface RoadmapTaskResponse {
  id: number;
  dayNumber: number;
  questionId: number;
  problemName: string;
  topicName: string;
  patternName: string | null;
  difficulty: 'Easy' | 'Medium' | 'Hard';
  leetcodeUrl: string;
  completed: boolean;
  completedAt: string | null;
}

export interface RoadmapDayResponse {
  id: number;
  dayNumber: number;
  date: string;
  status: 'locked' | 'upcoming' | 'active' | 'completed' | 'missed';
  totalTasks: number;
  completedTasks: number;
  tasks: RoadmapTaskResponse[];
}

export interface RoadmapTodayResponse {
  roadmapId: number;
  dayNumber: number;
  date: string;
  status: string;
  paceStatus: string;
  completedToday: number;
  targetToday: number;
  tasks: RoadmapTaskResponse[];
}

export interface ReplanProposalResponse {
  roadmapId: number;
  statusAssessment: 'ON_TRACK' | 'BEHIND' | 'AHEAD' | 'SEVERELY_BEHIND';
  daysBehindOrAhead: number;
  recommendedAction: string;
  proposalMessage: string;
  revisedDurationDays: number;
  revisedDailyTarget: number;
}

export interface RoadmapPreviewDayDto {
  dayNumber: number;
  date: string;
  totalQuestions: number;
  topics: string[];
}

export interface RoadmapPreviewResponse {
  durationDays: number;
  totalQuestions: number;
  dailyAverage: number;
  topicDistribution: Record<string, number>;
  difficultyDistribution: Record<string, number>;
  schedule: RoadmapPreviewDayDto[];
}

export interface PatternResponse {
  id: number;
  topicId: number;
  topicName: string;
  pattern: string;
  recognitionClues: string;
  coreIdea: string;
  typicalComplexity: string;
  problemCount: number;
}

// =============================================================================
// Code Battles Types
// =============================================================================

export type BattleDifficulty = 'EASY' | 'MEDIUM' | 'HARD';
export type BattleMode = 'FRIEND' | 'MATCHMAKING';
export type BattleVisibility = 'PRIVATE' | 'PUBLIC';
export type BattleStatus = 'WAITING_FOR_OPPONENT' | 'READY' | 'IN_PROGRESS' | 'JUDGING' | 'COMPLETED' | 'CANCELLED' | 'ABANDONED';
export type ParticipantRole = 'CREATOR' | 'OPPONENT';
export type ParticipantStatus = 'JOINED' | 'READY' | 'IN_PROGRESS' | 'SUBMITTED' | 'FORFEITED' | 'ABANDONED';
export type InvitationStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED' | 'CANCELLED';
export type BattleVerdict = 'QUEUED' | 'COMPILING' | 'RUNNING' | 'ACCEPTED' | 'WRONG_ANSWER' | 'PARTIAL' | 'COMPILATION_ERROR' | 'RUNTIME_ERROR' | 'TIME_LIMIT_EXCEEDED' | 'MEMORY_LIMIT_EXCEEDED' | 'OUTPUT_LIMIT_EXCEEDED' | 'INTERNAL_ERROR' | 'CANCELLED';

export interface BattleTestCaseDto {
  id: number;
  inputData: string;
  expectedOutput: string;
  testOrder: number;
  explanation?: string;
}

export interface BattleProblemDto {
  id: number;
  slug: string;
  title: string;
  difficulty: BattleDifficulty;
  topic: string;
  description: string;
  constraints?: string;
  examplesJson?: string;
  starterCode: string;
  timeLimitMs: number;
  memoryLimitMb: number;
}

export interface BattleParticipantDto {
  id: number;
  userId: number;
  username: string;
  fullName: string;
  avatar: string;
  role: ParticipantRole;
  status: ParticipantStatus;
  score: number;
  passedTestCases: number;
  totalTestCases: number;
  ratingDelta: number;
  xpAwarded: number;
  finishTime?: string;
}

export interface BattleUserInfo {
  id: number;
  username: string;
  fullName: string;
  avatar: string;
}

export interface BattleResponse {
  id: number;
  battleCode: string;
  mode: BattleMode;
  visibility: BattleVisibility;
  status: BattleStatus;
  language: string;
  difficulty: BattleDifficulty;
  durationSeconds: number;
  startTime?: string;
  endTime?: string;
  remainingSeconds: number;
  problem: BattleProblemDto;
  publicTestCases: BattleTestCaseDto[];
  participants: BattleParticipantDto[];
  winner?: BattleUserInfo | null;
  isDraw: boolean;
  createdBy: BattleUserInfo;
  createdAt: string;
}

export interface BattleCaseResultDto {
  testCaseId: number;
  verdict: BattleVerdict;
  runtimeMs: number;
  memoryKb: number;
  errorMessage?: string;
  isHidden: boolean;
}

export interface BattleSubmissionResponse {
  id: number;
  language: string;
  status: string;
  verdict: BattleVerdict;
  runtimeMs: number;
  memoryKb: number;
  passedTestCases: number;
  totalTestCases: number;
  errorMessage?: string;
  submittedAt: string;
  caseResults: BattleCaseResultDto[];
}

export interface BattleInvitationResponse {
  id: number;
  battleId: number;
  battleCode: string;
  inviterUsername: string;
  inviterAvatar: string;
  inviteeUsername: string;
  inviteeAvatar: string;
  status: InvitationStatus;
  language: string;
  difficulty: BattleDifficulty;
  durationSeconds: number;
  expiresAt: string;
  createdAt: string;
}

export interface MatchmakingRequest {
  language: string;
  difficulty: BattleDifficulty;
  durationSeconds: number;
}

export interface MatchmakingStatusResponse {
  queued: boolean;
  matched: boolean;
  battleId?: number;
  battleCode?: string;
  language?: string;
  difficulty?: string;
  durationSeconds: number;
}

export interface BattleLeaderboardEntry {
  userId: number;
  username: string;
  fullName: string;
  avatar: string;
  rating: number;
  wins: number;
  losses: number;
  draws: number;
  winStreak: number;
  peakRating: number;
  rank: number;
}

export interface UserRatingStatsResponse {
  userId: number;
  username: string;
  rating: number;
  peakRating: number;
  tier?: string;
  wins: number;
  losses: number;
  draws: number;
  winStreak: number;
  highestWinStreak: number;
  winRate: number;
}

export interface BattleCreateRequest {
  inviteeUsername: string;
  difficulty: BattleDifficulty;
  language: string;
  durationSeconds?: number;
  problemId?: number;
}

export interface BattleSubmitRequest {
  language: string;
  sourceCode: string;
}


