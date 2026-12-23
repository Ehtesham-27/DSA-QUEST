import { api, setAccessToken } from './client';
import type {
  RegisterRequest,
  LoginRequest,
  GoogleAuthRequest,
  AuthResponse,
  UserResponse,
} from './types';

export const authApi = {
  register: async (data: RegisterRequest): Promise<AuthResponse> => {
    // POST /api/auth/register does not return an access token directly; it returns safe user
    await api.post<UserResponse>('/api/auth/register', data, { skipAuth: true });
    // Immediately log in to obtain access token & set HttpOnly refresh cookie
    return authApi.login({
      identifier: data.username,
      password: data.password,
    });
  },

  login: async (data: LoginRequest): Promise<AuthResponse> => {
    const payload = { usernameOrEmail: data.identifier, ...data };
    const res = await api.post<AuthResponse>('/api/auth/login', payload, { skipAuth: true });
    if (res?.accessToken) {
      setAccessToken(res.accessToken);
    }
    return res;
  },

  googleLogin: async (data: GoogleAuthRequest): Promise<AuthResponse> => {
    const res = await api.post<AuthResponse>('/api/auth/google', data, { skipAuth: true });
    if (res?.accessToken) {
      setAccessToken(res.accessToken);
    }
    return res;
  },

  refresh: async (): Promise<AuthResponse> => {
    const res = await api.post<AuthResponse>('/api/auth/refresh', undefined, { skipAuth: true, retryOn401: false });
    if (res?.accessToken) {
      setAccessToken(res.accessToken);
    }
    return res;
  },

  logout: async (): Promise<void> => {
    try {
      await api.post<void>('/api/auth/logout', undefined, { retryOn401: false });
    } finally {
      setAccessToken(null);
    }
  },
};
