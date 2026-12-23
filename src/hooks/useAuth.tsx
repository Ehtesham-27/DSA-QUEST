import { createContext, useContext, useState, useEffect, useCallback, type ReactNode } from 'react';
import type { User } from '../types/auth';
import { authApi } from '../services/api/authApi';
import { userApi } from '../services/api/userApi';
import { setOnAuthFailed } from '../services/api/client';
import type { AuthResponse, UpdateProfileRequest, UpdateSettingsRequest } from '../services/api/types';
import { findUserByUsernameOrEmail, resetPasswordForUser } from '../services/userDatabase';

interface AuthContextType {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (identifier: string, password: string, rememberMe?: boolean) => Promise<void>;
  googleLogin: (idToken: string, linkPassword?: string) => Promise<void>;
  register: (params: { fullName: string; username: string; email: string; password: string; avatar?: string }) => Promise<User>;
  logout: () => Promise<void>;
  updateProfile: (updates: Partial<User>) => Promise<void>;
  resetPassword: (identifier: string, newPassword: string) => Promise<void>;
}

const AuthContext = createContext<AuthContextType | null>(null);

async function loadUser(account: AuthResponse['user'], registration?: { avatar?: string }): Promise<User> {
  const [profile, settings] = await Promise.all([
    userApi.getProfile().catch(() => null),
    userApi.getSettings().catch(() => null),
  ]);

  return {
    id: account.id,
    fullName: profile?.fullName || account.fullName,
    username: account.username,
    email: account.email,
    avatar: profile?.avatar || registration?.avatar || 'warrior',
    dailyGoal: settings?.dailyGoal || (registration ? 6 : profile?.dailyGoal || 6),
    createdAt: account.createdAt,
    challengeStartDate: settings?.challengeStartDate || null,
    onboardingComplete: settings?.onboardingComplete ?? !registration,
    timezone: settings?.timezone || profile?.timezone,
  };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    setOnAuthFailed(() => setUser(null));
    async function restoreSession() {
      try {
        const response = await authApi.refresh();
        if (response?.user) setUser(await loadUser(response.user));
      } catch {
        setUser(null);
      } finally {
        setIsLoading(false);
      }
    }
    restoreSession();
  }, []);

  const signIn = useCallback(async (request: Promise<AuthResponse>) => {
    setIsLoading(true);
    try {
      const response = await request;
      setUser(await loadUser(response.user));
    } finally {
      setIsLoading(false);
    }
  }, []);

  const login = useCallback((identifier: string, password: string) =>
    signIn(authApi.login({ identifier, password })), [signIn]);

  const googleLogin = useCallback((idToken: string, linkPassword?: string) =>
    signIn(authApi.googleLogin({ idToken, linkPassword })), [signIn]);

  const register = useCallback(async (params: {
    fullName: string;
    username: string;
    email: string;
    password: string;
    avatar?: string;
  }): Promise<User> => {
    setIsLoading(true);
    try {
      const authRes = await authApi.register({
        fullName: params.fullName,
        username: params.username,
        email: params.email,
        password: params.password,
      });

      if (params.avatar) {
        await userApi.updateProfile({ avatar: params.avatar }).catch(() => null);
      }

      const newUser = await loadUser(authRes.user, params);
      setUser(newUser);
      return newUser;
    } finally {
      setIsLoading(false);
    }
  }, []);

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } catch {
      // Ignore network errors on logout
    } finally {
      setUser(null);
    }
  }, []);

  const updateProfile = useCallback(async (updates: Partial<User>) => {
    if (!user) return;
    const profileUpdates: UpdateProfileRequest = {};
    if (updates.fullName !== undefined) profileUpdates.fullName = updates.fullName;
    if (updates.avatar !== undefined) profileUpdates.avatar = updates.avatar;
    if (updates.dailyGoal !== undefined) profileUpdates.dailyGoal = updates.dailyGoal;
    if (updates.timezone !== undefined) profileUpdates.timezone = updates.timezone;

    const settingsUpdates: UpdateSettingsRequest = {};
    if (updates.dailyGoal !== undefined) settingsUpdates.dailyGoal = updates.dailyGoal;
    if (updates.challengeStartDate !== undefined) settingsUpdates.challengeStartDate = updates.challengeStartDate;
    if (updates.onboardingComplete !== undefined) settingsUpdates.onboardingComplete = updates.onboardingComplete;

    const [updatedProfile, updatedSettings] = await Promise.all([
      Object.keys(profileUpdates).length > 0 ? userApi.updateProfile(profileUpdates).catch(() => null) : null,
      Object.keys(settingsUpdates).length > 0 ? userApi.updateSettings(settingsUpdates).catch(() => null) : null,
    ]);

    const updatedUser: User = {
      ...user,
      ...updates,
      avatar: updatedProfile?.avatar || updates.avatar || user.avatar,
      fullName: updatedProfile?.fullName || updates.fullName || user.fullName,
      dailyGoal: updatedSettings?.dailyGoal || updatedProfile?.dailyGoal || updates.dailyGoal || user.dailyGoal,
      onboardingComplete: updatedSettings?.onboardingComplete ?? updates.onboardingComplete ?? user.onboardingComplete,
      challengeStartDate: updatedSettings?.challengeStartDate ?? updates.challengeStartDate ?? user.challengeStartDate,
    };

    setUser(updatedUser);
  }, [user]);

  const resetPassword = useCallback(async (identifier: string, newPassword: string) => {
    const foundUser = await findUserByUsernameOrEmail(identifier);
    if (foundUser) {
      await resetPasswordForUser(String(foundUser.id), newPassword);
    } else {
      throw new Error('User not found in local records. Please check the identifier or re-register.');
    }
  }, []);

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        isLoading,
        login,
        googleLogin,
        register,
        logout,
        updateProfile,
        resetPassword,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider');
  return ctx;
}
