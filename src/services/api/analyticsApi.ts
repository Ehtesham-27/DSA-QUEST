import { api } from './client';
import type {
  AnalyticsOverviewResponse,
  DailyAnalyticsResponse,
  WeeklyAnalyticsResponse,
  MonthlyAnalyticsResponse,
  DifficultyAnalyticsResponse,
  TopicAnalyticsResponse,
  FocusAnalyticsResponse,
} from './types';

export const analyticsApi = {
  getOverview: (): Promise<AnalyticsOverviewResponse> => {
    return api.get<AnalyticsOverviewResponse>('/api/analytics/overview');
  },

  getDaily: (startDate?: string, endDate?: string): Promise<DailyAnalyticsResponse[]> => {
    const query = new URLSearchParams();
    if (startDate) query.set('startDate', startDate);
    if (endDate) query.set('endDate', endDate);
    const qs = query.toString();
    return api.get<DailyAnalyticsResponse[]>(`/api/analytics/daily${qs ? `?${qs}` : ''}`);
  },

  getWeekly: (weeks?: number): Promise<WeeklyAnalyticsResponse[]> => {
    const query = new URLSearchParams();
    if (weeks !== undefined) query.set('weeks', String(weeks));
    const qs = query.toString();
    return api.get<WeeklyAnalyticsResponse[]>(`/api/analytics/weekly${qs ? `?${qs}` : ''}`);
  },

  getMonthly: (months?: number): Promise<MonthlyAnalyticsResponse[]> => {
    const query = new URLSearchParams();
    if (months !== undefined) query.set('months', String(months));
    const qs = query.toString();
    return api.get<MonthlyAnalyticsResponse[]>(`/api/analytics/monthly${qs ? `?${qs}` : ''}`);
  },

  getDifficulty: (): Promise<DifficultyAnalyticsResponse> => {
    return api.get<DifficultyAnalyticsResponse>('/api/analytics/difficulty');
  },

  getTopics: (): Promise<TopicAnalyticsResponse> => {
    return api.get<TopicAnalyticsResponse>('/api/analytics/topics');
  },

  getFocus: (): Promise<FocusAnalyticsResponse> => {
    return api.get<FocusAnalyticsResponse>('/api/analytics/focus');
  },
};
