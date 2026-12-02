import { api } from './client';
import type {
  XpResponse,
  XpTransactionResponse,
  XpSummaryResponse,
  AchievementResponse,
  AchievementSummaryResponse,
  StreakResponse,
  StreakHistoryItemResponse,
  PageResponse,
} from './types';

export const gamificationApi = {
  getXp: (): Promise<XpResponse> => {
    return api.get<XpResponse>('/api/gamification/xp');
  },

  getXpHistory: (params?: { page?: number; size?: number; type?: string }): Promise<PageResponse<XpTransactionResponse>> => {
    const query = new URLSearchParams();
    if (params?.page !== undefined) query.set('page', String(params.page));
    if (params?.size !== undefined) query.set('size', String(params.size));
    if (params?.type) query.set('type', params.type);

    const qs = query.toString();
    return api.get<PageResponse<XpTransactionResponse>>(`/api/gamification/xp/history${qs ? `?${qs}` : ''}`);
  },

  getXpSummary: (): Promise<XpSummaryResponse> => {
    return api.get<XpSummaryResponse>('/api/gamification/xp/summary');
  },

  getAchievements: (): Promise<AchievementResponse[]> => {
    return api.get<AchievementResponse[]>('/api/gamification/achievements');
  },

  getUnlockedAchievements: (): Promise<AchievementResponse[]> => {
    return api.get<AchievementResponse[]>('/api/gamification/achievements/unlocked');
  },

  getLockedAchievements: (): Promise<AchievementResponse[]> => {
    return api.get<AchievementResponse[]>('/api/gamification/achievements/locked');
  },

  getAchievementSummary: (): Promise<AchievementSummaryResponse> => {
    return api.get<AchievementSummaryResponse>('/api/gamification/achievements/summary');
  },

  getStreak: (): Promise<StreakResponse> => {
    return api.get<StreakResponse>('/api/gamification/streak');
  },

  getStreakHistory: (): Promise<StreakHistoryItemResponse[]> => {
    return api.get<StreakHistoryItemResponse[]>('/api/gamification/streak/history');
  },
};
