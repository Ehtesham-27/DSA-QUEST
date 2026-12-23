import type { QuestionStatus } from '../../types';
import { api } from './client';
import type { QuestionProgressResponse, UpdateQuestionProgressRequest, BackendProgressStatus } from './types';

export function toBackendStatus(status: QuestionStatus): BackendProgressStatus {
  switch (status) {
    case 'Done': return 'DONE';
    case 'In Progress': return 'IN_PROGRESS';
    default: return 'NOT_STARTED';
  }
}

export const progressApi = {
  getAllProgress: (): Promise<QuestionProgressResponse[]> => {
    return api.get<QuestionProgressResponse[]>('/api/progress');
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
