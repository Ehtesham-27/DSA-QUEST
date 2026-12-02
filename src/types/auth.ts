// ===== AUTHENTICATION & USER TYPES =====

export interface User {
  id: string | number;
  fullName: string;
  username: string;
  email: string;
  passwordHash?: string; // Optional (not present for backend authenticated users)
  salt?: string;         // Optional (not present for backend authenticated users)
  avatar: string;       // Avatar identifier: 'warrior' | 'wizard' | 'ninja' | 'archer' | 'paladin' | 'scholar'
  dailyGoal: number;    // Supported options: 4, 6, 8
  createdAt: string;    // ISO date
  challengeStartDate?: string | null;
  onboardingComplete: boolean;
  timezone?: string;
}

export interface AuthSession {
  token: string;
  userId: string;
  username: string;
  email: string;
  fullName: string;
  avatar: string;
  createdAt: string;
}

export interface PasswordStrength {
  score: number; // 0 to 4
  label: 'Very Weak' | 'Weak' | 'Fair' | 'Good' | 'Strong';
  color: string;
  hasMinLength: boolean;
  hasUppercase: boolean;
  hasLowercase: boolean;
  hasNumber: boolean;
  hasSpecial: boolean;
}

export const AVATAR_OPTIONS = [
  { id: 'warrior', label: 'Warrior', iconName: 'Swords', color: '#F2B8A8', desc: 'Brave solver attacking hard challenges' },
  { id: 'wizard', label: 'Wizard', iconName: 'Sparkles', color: '#D1C5F4', desc: 'Master of clever algorithms & magic shortcuts' },
  { id: 'ninja', label: 'Ninja', iconName: 'Zap', color: '#BBD5ED', desc: 'Stealthy, swift one-pass problem crusher' },
  { id: 'archer', label: 'Archer', iconName: 'Target', color: '#B9D8C5', desc: 'Precise target hitter with binary search accuracy' },
  { id: 'paladin', label: 'Paladin', iconName: 'Shield', color: '#F4D99D', desc: 'Steadfast defender of daily consistency' },
  { id: 'scholar', label: 'Scholar', iconName: 'BookOpen', color: '#E58D8D', desc: 'Deep pattern analyst & revision champion' },
] as const;

export type AvatarId = typeof AVATAR_OPTIONS[number]['id'];
