import { api } from './client';
import type {
  BattleResponse,
  BattleProblemDto,
  BattleInvitationResponse,
  BattleSubmissionResponse,
  BattleCreateRequest,
  BattleSubmitRequest,
  MatchmakingRequest,
  MatchmakingStatusResponse,
  BattleLeaderboardEntry,
  UserRatingStatsResponse,
  PageResponse,
} from './types';

export const battleApi = {
  getProblems: (): Promise<BattleProblemDto[]> => {
    return api.get<BattleProblemDto[]>('/api/battles/problems');
  },

  getProblem: (id: number): Promise<BattleProblemDto> => {
    return api.get<BattleProblemDto>(`/api/battles/problems/${id}`);
  },

  createInvitation: (data: BattleCreateRequest): Promise<BattleResponse> => {
    return api.post<BattleResponse>('/api/battles/invitations', data);
  },

  getIncomingInvitations: (): Promise<BattleInvitationResponse[]> => {
    return api.get<BattleInvitationResponse[]>('/api/battles/invitations/incoming');
  },

  getOutgoingInvitations: (): Promise<BattleInvitationResponse[]> => {
    return api.get<BattleInvitationResponse[]>('/api/battles/invitations/outgoing');
  },

  acceptInvitation: (id: number): Promise<BattleResponse> => {
    return api.post<BattleResponse>(`/api/battles/invitations/${id}/accept`);
  },

  declineInvitation: (id: number): Promise<void> => {
    return api.post<void>(`/api/battles/invitations/${id}/decline`);
  },

  cancelInvitation: (id: number): Promise<void> => {
    return api.post<void>(`/api/battles/invitations/${id}/cancel`);
  },

  getBattle: (id: number): Promise<BattleResponse> => {
    return api.get<BattleResponse>(`/api/battles/${id}`);
  },

  getBattleByCode: (code: string): Promise<BattleResponse> => {
    return api.get<BattleResponse>(`/api/battles/code/${code}`);
  },

  markReady: (id: number): Promise<BattleResponse> => {
    return api.post<BattleResponse>(`/api/battles/${id}/ready`);
  },

  submitCode: (id: number, data: BattleSubmitRequest): Promise<BattleSubmissionResponse> => {
    return api.post<BattleSubmissionResponse>(`/api/battles/${id}/submissions`, data);
  },

  getSubmissions: (id: number): Promise<BattleSubmissionResponse[]> => {
    return api.get<BattleSubmissionResponse[]>(`/api/battles/${id}/submissions`);
  },

  forfeitBattle: (id: number): Promise<BattleResponse> => {
    return api.post<BattleResponse>(`/api/battles/${id}/forfeit`);
  },

  getBattleHistory: (page = 0, size = 10): Promise<PageResponse<BattleResponse>> => {
    return api.get<PageResponse<BattleResponse>>(`/api/battles/history?page=${page}&size=${size}`);
  },

  joinMatchmaking: (data: MatchmakingRequest): Promise<MatchmakingStatusResponse> => {
    return api.post<MatchmakingStatusResponse>('/api/battles/matchmaking/join', data);
  },

  getMatchmakingStatus: (): Promise<MatchmakingStatusResponse> => {
    return api.get<MatchmakingStatusResponse>('/api/battles/matchmaking/status');
  },

  leaveMatchmaking: (): Promise<void> => {
    return api.delete<void>('/api/battles/matchmaking/queue');
  },

  getLeaderboard: (page = 0, size = 20): Promise<PageResponse<BattleLeaderboardEntry>> => {
    return api.get<PageResponse<BattleLeaderboardEntry>>(`/api/battles/leaderboard?page=${page}&size=${size}`);
  },

  getMyStats: (): Promise<UserRatingStatsResponse> => {
    return api.get<UserRatingStatsResponse>('/api/battles/stats/me');
  },

  getPlayerStats: (username: string): Promise<UserRatingStatsResponse> => {
    return api.get<UserRatingStatsResponse>(`/api/battles/players/${username}/stats`);
  },
};
