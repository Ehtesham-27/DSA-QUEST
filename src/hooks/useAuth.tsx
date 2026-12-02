import { createContext, useContext, useState, useEffect, useCallback, type ReactNode } from 'react';
import type { User, AuthSession } from '../types/auth';
import { authApi, userApi, setOnAuthFailed } from '../services/api';
import { findUserByUsernameOrEmail, resetPasswordForUser } from '../services/userDatabase';

interface AuthContextType {
  user: User | null;
  session: AuthSession | null;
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

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [session, setSession] = useState<AuthSession | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  // Silent session restoration on application boot via HttpOnly refresh cookie
  useEffect(() => {
    setOnAuthFailed(() => {
      setUser(null);
      setSession(null);
    });

    async function restoreSession() {
      try {
        const authRes = await authApi.refresh();
        if (authRes?.user) {
          const [profile, settings] = await Promise.all([
            userApi.getProfile().catch(() => null),
            userApi.getSettings().catch(() => null),
          ]);

          const combinedUser: User = {
            id: authRes.user.id,
            fullName: profile?.fullName || authRes.user.fullName,
            username: authRes.user.username,
            email: authRes.user.email,
            avatar: profile?.avatar || 'warrior',
            dailyGoal: settings?.dailyGoal || profile?.dailyGoal || 6,
            createdAt: authRes.user.createdAt,
            challengeStartDate: settings?.challengeStartDate || null,
            onboardingComplete: settings?.onboardingComplete ?? true,
            timezone: settings?.timezone || profile?.timezone,
          };

          setUser(combinedUser);
          setSession({
            token: authRes.accessToken,
            userId: String(authRes.user.id),
            username: authRes.user.username,
            email: authRes.user.email,
            fullName: combinedUser.fullName,
            avatar: combinedUser.avatar,
            createdAt: authRes.user.createdAt,
          });
        }
      } catch {
        setUser(null);
        setSession(null);
      } finally {
        setIsLoading(false);
      }
    }

    restoreSession();
  }, []);

  const login = useCallback(async (identifier: string, password: string, _rememberMe: boolean = true) => {
    setIsLoading(true);
    try {
      const authRes = await authApi.login({ identifier, password });
      const [profile, settings] = await Promise.all([
        userApi.getProfile().catch(() => null),
        userApi.getSettings().catch(() => null),
      ]);

      const combinedUser: User = {
        id: authRes.user.id,
        fullName: profile?.fullName || authRes.user.fullName,
        username: authRes.user.username,
        email: authRes.user.email,
        avatar: profile?.avatar || 'warrior',
        dailyGoal: settings?.dailyGoal || profile?.dailyGoal || 6,
        createdAt: authRes.user.createdAt,
        challengeStartDate: settings?.challengeStartDate || null,
        onboardingComplete: settings?.onboardingComplete ?? true,
        timezone: settings?.timezone || profile?.timezone,
      };

      setUser(combinedUser);
      setSession({
        token: authRes.accessToken,
        userId: String(authRes.user.id),
        username: authRes.user.username,
        email: authRes.user.email,
        fullName: combinedUser.fullName,
        avatar: combinedUser.avatar,
        createdAt: authRes.user.createdAt,
      });
    } finally {
      setIsLoading(false);
    }
  }, []);

  const googleLogin = useCallback(async (idToken: string, linkPassword?: string) => {
    setIsLoading(true);
    try {
      const authRes = await authApi.googleLogin({ idToken, linkPassword });
      const [profile, settings] = await Promise.all([
        userApi.getProfile().catch(() => null),
        userApi.getSettings().catch(() => null),
      ]);

      const combinedUser: User = {
        id: authRes.user.id,
        fullName: profile?.fullName || authRes.user.fullName,
        username: authRes.user.username,
        email: authRes.user.email,
        avatar: profile?.avatar || 'warrior',
        dailyGoal: settings?.dailyGoal || profile?.dailyGoal || 6,
        createdAt: authRes.user.createdAt,
        challengeStartDate: settings?.challengeStartDate || null,
        onboardingComplete: settings?.onboardingComplete ?? true,
        timezone: settings?.timezone || profile?.timezone,
      };

      setUser(combinedUser);
      setSession({
        token: authRes.accessToken,
        userId: String(authRes.user.id),
        username: authRes.user.username,
        email: authRes.user.email,
        fullName: combinedUser.fullName,
        avatar: combinedUser.avatar,
        createdAt: authRes.user.createdAt,
      });
    } finally {
      setIsLoading(false);
    }
  }, []);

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

      const [profile, settings] = await Promise.all([
        userApi.getProfile().catch(() => null),
        userApi.getSettings().catch(() => null),
      ]);

      const newUser: User = {
        id: authRes.user.id,
        fullName: profile?.fullName || authRes.user.fullName,
        username: authRes.user.username,
        email: authRes.user.email,
        avatar: profile?.avatar || params.avatar || 'warrior',
        dailyGoal: settings?.dailyGoal || 6,
        createdAt: authRes.user.createdAt,
        challengeStartDate: settings?.challengeStartDate || null,
        onboardingComplete: settings?.onboardingComplete ?? false,
        timezone: settings?.timezone || profile?.timezone,
      };

      setUser(newUser);
      setSession({
        token: authRes.accessToken,
        userId: String(authRes.user.id),
        username: authRes.user.username,
        email: authRes.user.email,
        fullName: newUser.fullName,
        avatar: newUser.avatar,
        createdAt: authRes.user.createdAt,
      });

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
      setSession(null);
    }
  }, []);

  const updateProfile = useCallback(async (updates: Partial<User>) => {
    if (!user) return;
    const profileUpdates: any = {};
    if (updates.fullName !== undefined) profileUpdates.fullName = updates.fullName;
    if (updates.avatar !== undefined) profileUpdates.avatar = updates.avatar;
    if (updates.dailyGoal !== undefined) profileUpdates.dailyGoal = updates.dailyGoal;
    if (updates.timezone !== undefined) profileUpdates.timezone = updates.timezone;

    const settingsUpdates: any = {};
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
    if (session) {
      setSession({
        ...session,
        fullName: updatedUser.fullName,
        avatar: updatedUser.avatar,
      });
    }
  }, [user, session]);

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
        session,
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
