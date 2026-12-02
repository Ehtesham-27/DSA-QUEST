import { api } from './client';
import type {
  ChallengeOverviewResponse,
  ChallengeDayResponse,
  ChallengeProgressResponse,
  UpdateChallengeSettingsRequest,
} from './types';

export const challengeApi = {
  getOverview: (): Promise<ChallengeOverviewResponse> => {
    return api.get<ChallengeOverviewResponse>('/api/challenge');
  },

  getDays: (): Promise<ChallengeDayResponse[]> => {
    return api.get<ChallengeDayResponse[]>('/api/challenge/days');
  },

  getDay: (dayNumber: number): Promise<ChallengeDayResponse> => {
    return api.get<ChallengeDayResponse>(`/api/challenge/days/${dayNumber}`);
  },

  getToday: (): Promise<ChallengeDayResponse> => {
    return api.get<ChallengeDayResponse>('/api/challenge/today');
  },

  getProgress: (): Promise<ChallengeProgressResponse> => {
    return api.get<ChallengeProgressResponse>('/api/challenge/progress');
  },

  updateSettings: (data: UpdateChallengeSettingsRequest): Promise<ChallengeOverviewResponse> => {
    return api.put<ChallengeOverviewResponse>('/api/challenge/settings', data);
  },
};
