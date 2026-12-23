import { api } from './client';
import type { ActivityLogResponse, XpTransactionResponse, AchievementResponse, StreakHistoryItemResponse, PageResponse } from './types';

export const gamificationApi = {
  getActivityLog: () => api.get<PageResponse<ActivityLogResponse>>('/api/activity/log?page=0&size=50'),

  getXpHistory: (params?: { page?: number; size?: number; type?: string }): Promise<PageResponse<XpTransactionResponse>> => {
    const query = new URLSearchParams();
    if (params?.page !== undefined) query.set('page', String(params.page));
    if (params?.size !== undefined) query.set('size', String(params.size));
    if (params?.type) query.set('type', params.type);

    const qs = query.toString();
    return api.get<PageResponse<XpTransactionResponse>>(`/api/gamification/xp/history${qs ? `?${qs}` : ''}`);
  },

  getAchievements: (): Promise<AchievementResponse[]> => {
    return api.get<AchievementResponse[]>('/api/gamification/achievements');
  },

  getStreakHistory: (): Promise<StreakHistoryItemResponse[]> => {
    return api.get<StreakHistoryItemResponse[]>('/api/gamification/streak/history');
  },
};
