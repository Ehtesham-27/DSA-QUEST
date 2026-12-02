import { api } from './client';
import type {
  FocusSessionResponse,
  FocusSummaryResponse,
  StartFocusSessionRequest,
} from './types';

export const focusApi = {
  startSession: (data?: StartFocusSessionRequest): Promise<FocusSessionResponse> => {
    return api.post<FocusSessionResponse>('/api/focus/start', data || {});
  },

  finishSession: (id: string): Promise<FocusSessionResponse> => {
    return api.post<FocusSessionResponse>(`/api/focus/${id}/finish`);
  },

  getActiveSession: (): Promise<FocusSessionResponse | null> => {
    return api.get<FocusSessionResponse | null>('/api/focus/active');
  },

  getSessions: (): Promise<FocusSessionResponse[]> => {
    return api.get<FocusSessionResponse[]>('/api/focus/sessions');
  },

  getSummary: (): Promise<FocusSummaryResponse> => {
    return api.get<FocusSummaryResponse>('/api/focus/summary');
  },
};
