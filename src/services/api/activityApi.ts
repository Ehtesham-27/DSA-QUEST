import { api } from './client';
import type { ActivityLogResponse, PageResponse } from './types';

export const activityApi = {
  getActivityLog: (page: number = 0, size: number = 20): Promise<PageResponse<ActivityLogResponse>> => {
    return api.get<PageResponse<ActivityLogResponse>>(`/api/activity/log?page=${page}&size=${size}`);
  },
};
