import { api } from './client';
import type { AnalyticsOverviewResponse, FocusAnalyticsResponse } from './types';

export const analyticsApi = {
  getOverview: (): Promise<AnalyticsOverviewResponse> => {
    return api.get<AnalyticsOverviewResponse>('/api/analytics/overview');
  },

  getFocus: (): Promise<FocusAnalyticsResponse> => {
    return api.get<FocusAnalyticsResponse>('/api/analytics/focus');
  },
};
