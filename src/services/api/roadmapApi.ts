import { api } from './client';
import type {
  CreateRoadmapRequest,
  AcceptReplanRequest,
  RoadmapOverviewResponse,
  RoadmapDayResponse,
  RoadmapTodayResponse,
  ReplanProposalResponse,
  RoadmapPreviewResponse,
} from './types';

export const roadmapApi = {
  previewSchedule: (data: CreateRoadmapRequest): Promise<RoadmapPreviewResponse> => {
    return api.post<RoadmapPreviewResponse>('/api/roadmap/preview', data);
  },

  createRoadmap: (data: CreateRoadmapRequest): Promise<RoadmapOverviewResponse> => {
    return api.post<RoadmapOverviewResponse>('/api/roadmap', data);
  },

  getActiveRoadmap: (): Promise<RoadmapOverviewResponse> => {
    return api.get<RoadmapOverviewResponse>('/api/roadmap/active');
  },

  getTodayTasks: (): Promise<RoadmapTodayResponse> => {
    return api.get<RoadmapTodayResponse>('/api/roadmap/today');
  },

  getRoadmapDays: (roadmapId: number): Promise<RoadmapDayResponse[]> => {
    return api.get<RoadmapDayResponse[]>(`/api/roadmap/${roadmapId}/days`);
  },

  getReplanProposal: (roadmapId: number): Promise<ReplanProposalResponse> => {
    return api.get<ReplanProposalResponse>(`/api/roadmap/${roadmapId}/replan-proposal`);
  },

  acceptReplan: (roadmapId: number, data: AcceptReplanRequest): Promise<RoadmapOverviewResponse> => {
    return api.post<RoadmapOverviewResponse>(`/api/roadmap/${roadmapId}/replan-accept`, data);
  },
};
