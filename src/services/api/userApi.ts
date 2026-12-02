import { api } from './client';
import type {
  UserProfileResponse,
  UpdateProfileRequest,
  UserSettingsResponse,
  UpdateSettingsRequest,
} from './types';

export const userApi = {
  getProfile: (): Promise<UserProfileResponse> => {
    return api.get<UserProfileResponse>('/api/user/profile');
  },

  updateProfile: (data: UpdateProfileRequest): Promise<UserProfileResponse> => {
    return api.put<UserProfileResponse>('/api/user/profile', data);
  },

  getSettings: (): Promise<UserSettingsResponse> => {
    return api.get<UserSettingsResponse>('/api/user/settings');
  },

  updateSettings: (data: UpdateSettingsRequest): Promise<UserSettingsResponse> => {
    return api.put<UserSettingsResponse>('/api/user/settings', data);
  },
};
