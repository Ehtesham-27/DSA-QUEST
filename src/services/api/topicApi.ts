import { api } from './client';
import type { TopicResponse } from './types';

export const topicApi = {
  getTopics: (): Promise<TopicResponse[]> => {
    return api.get<TopicResponse[]>('/api/topics');
  },

  getTopic: (id: number): Promise<TopicResponse> => {
    return api.get<TopicResponse>(`/api/topics/${id}`);
  },
};
