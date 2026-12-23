import { api } from './client';
import type { ChallengeOverviewResponse, ChallengeDayResponse, UpdateChallengeSettingsRequest } from './types';

export const challengeApi = {
  getDays: (): Promise<ChallengeDayResponse[]> => {
    return api.get<ChallengeDayResponse[]>('/api/challenge/days');
  },

  updateSettings: (data: UpdateChallengeSettingsRequest): Promise<ChallengeOverviewResponse> => {
    return api.put<ChallengeOverviewResponse>('/api/challenge/settings', data);
  },
};
