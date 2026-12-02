import { api } from './client';
import type {
  QuestionResponse,
  RoadmapTopicResponse,
  PatternResponse,
  PageResponse,
  QuestionFilterParams,
} from './types';

export const questionApi = {
  getQuestions: (params?: QuestionFilterParams): Promise<PageResponse<QuestionResponse>> => {
    const query = new URLSearchParams();
    if (params?.page !== undefined) query.set('page', String(params.page));
    if (params?.size !== undefined) query.set('size', String(params.size));
    if (params?.search) query.set('search', params.search);
    if (params?.topicId) query.set('topicId', String(params.topicId));
    if (params?.difficulty) query.set('difficulty', params.difficulty);
    if (params?.status) query.set('status', params.status);
    if (params?.sortBy) query.set('sortBy', params.sortBy);
    if (params?.sortDir) query.set('sortDir', params.sortDir);

    const qs = query.toString();
    return api.get<PageResponse<QuestionResponse>>(`/api/questions${qs ? `?${qs}` : ''}`);
  },

  getQuestion: (id: number): Promise<QuestionResponse> => {
    return api.get<QuestionResponse>(`/api/questions/${id}`);
  },

  getRoadmap: (): Promise<RoadmapTopicResponse[]> => {
    return api.get<RoadmapTopicResponse[]>('/api/questions/roadmap');
  },

  getPatterns: (): Promise<PatternResponse[]> => {
    return api.get<PatternResponse[]>('/api/questions/patterns');
  },
};
