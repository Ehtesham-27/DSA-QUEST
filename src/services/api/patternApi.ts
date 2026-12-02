import { api } from './client';
import type { PatternResponse } from './types';

export const patternApi = {
  getPatterns: (): Promise<PatternResponse[]> => {
    return api.get<PatternResponse[]>('/api/patterns');
  },

  getPattern: (id: number): Promise<PatternResponse> => {
    return api.get<PatternResponse>(`/api/patterns/${id}`);
  },

  getPatternsByTopic: (topicId: number): Promise<PatternResponse[]> => {
    return api.get<PatternResponse[]>(`/api/patterns/topic/${topicId}`);
  },
};
