import { api } from './client';
import type {
  QuestionProgressResponse,
  ProgressSummaryResponse,
  UpdateQuestionProgressRequest,
  BackendProgressStatus,
} from './types';

export const progressApi = {
  getAllProgress: (): Promise<QuestionProgressResponse[]> => {
    return api.get<QuestionProgressResponse[]>('/api/progress');
  },

  getProgressSummary: (): Promise<ProgressSummaryResponse> => {
    return api.get<ProgressSummaryResponse>('/api/progress/summary');
  },

  getProgress: (questionId: number): Promise<QuestionProgressResponse> => {
    return api.get<QuestionProgressResponse>(`/api/progress/${questionId}`);
  },

  updateProgress: (
    questionId: number,
    data: UpdateQuestionProgressRequest
  ): Promise<QuestionProgressResponse> => {
    return api.put<QuestionProgressResponse>(`/api/progress/${questionId}`, data);
  },

  updateStatus: (
    questionId: number,
    status: BackendProgressStatus
  ): Promise<QuestionProgressResponse> => {
    return api.patch<QuestionProgressResponse>(`/api/progress/${questionId}/status`, { status });
  },

  updateNotes: (questionId: number, notes: string): Promise<QuestionProgressResponse> => {
    return api.patch<QuestionProgressResponse>(`/api/progress/${questionId}/notes`, { notes });
  },

  toggleRevision: (questionId: number, flag?: boolean): Promise<QuestionProgressResponse> => {
    return api.patch<QuestionProgressResponse>(`/api/progress/${questionId}/revision`, { flag });
  },

  toggleReattempt: (questionId: number, flag?: boolean): Promise<QuestionProgressResponse> => {
    return api.patch<QuestionProgressResponse>(`/api/progress/${questionId}/reattempt`, { flag });
  },
};
