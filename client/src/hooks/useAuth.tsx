import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { authApi } from '../api/endpoints';
import { onUnauthorized, setToken } from '../api/http';
import { loadSession, readSession, storeSession, type Session } from '../logic/session';

interface Auth {
  session: Session | null;
  isAdmin: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<Auth | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(() => {
    const stored = loadSession();
    setToken(stored?.token ?? null);
    return stored;
  });

  const apply = useCallback((next: Session | null) => {
    setToken(next?.token ?? null);
    storeSession(next?.token ?? null);
    setSession(next);
  }, []);

  const logout = useCallback(() => apply(null), [apply]);

  const login = useCallback(
    async (email: string, password: string) => {
      const { accessToken } = await authApi.login(email, password);
      apply(readSession(accessToken));
    },
    [apply],
  );

  const register = useCallback(
    async (email: string, password: string) => {
      await authApi.register(email, password);
      await login(email, password);
    },
    [login],
  );

  useEffect(() => {
    onUnauthorized(logout);
    if (!session) {
      return;
    }
    const timer = setTimeout(logout, session.expiresAt - Date.now());
    return () => clearTimeout(timer);
  }, [session, logout]);

  const value = useMemo(
    () => ({ session, isAdmin: session?.role === 'ADMIN', login, register, logout }),
    [session, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): Auth {
  const auth = useContext(AuthContext);
  if (!auth) {
    throw new Error('AuthProvider is missing');
  }
  return auth;
}
