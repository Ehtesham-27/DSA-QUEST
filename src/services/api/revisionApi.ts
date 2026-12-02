import { api } from './client';
import type {
  RevisionResponse,
  CreateRevisionRequest,
  UpdateRevisionRequest,
  PageResponse,
  RevisionFilterParams,
} from './types';

export const revisionApi = {
  getRevisions: (params?: RevisionFilterParams): Promise<PageResponse<RevisionResponse>> => {
    const query = new URLSearchParams();
    if (params?.page !== undefined) query.set('page', String(params.page));
    if (params?.size !== undefined) query.set('size', String(params.size));
    if (params?.status) query.set('status', params.status);
    if (params?.topicId) query.set('topicId', String(params.topicId));

    const qs = query.toString();
    return api.get<PageResponse<RevisionResponse>>(`/api/revisions${qs ? `?${qs}` : ''}`);
  },

  getToday: (): Promise<RevisionResponse[]> => {
    return api.get<RevisionResponse[]>('/api/revisions/today');
  },

  getUpcoming: (): Promise<RevisionResponse[]> => {
    return api.get<RevisionResponse[]>('/api/revisions/upcoming');
  },

  getRevision: (id: string): Promise<RevisionResponse> => {
    return api.get<RevisionResponse>(`/api/revisions/${id}`);
  },

  createRevision: (data: CreateRevisionRequest): Promise<RevisionResponse> => {
    return api.post<RevisionResponse>('/api/revisions', data);
  },

  updateRevision: (id: string, data: UpdateRevisionRequest): Promise<RevisionResponse> => {
    return api.put<RevisionResponse>(`/api/revisions/${id}`, data);
  },

  completeRevision: (id: string): Promise<RevisionResponse> => {
    return api.patch<RevisionResponse>(`/api/revisions/${id}/complete`);
  },

  deleteRevision: (id: string): Promise<void> => {
    return api.delete<void>(`/api/revisions/${id}`);
  },
};
