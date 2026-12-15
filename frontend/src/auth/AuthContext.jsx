import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { ApiClient } from '../api/ApiClient.js';

const STORAGE_KEY = 'agriconnect.session';
const AuthContext = createContext(null);

/**
 * The session lives in sessionStorage, so it ends when the tab closes. The token is only ever sent
 * in the Authorization header; the backend remains the real security boundary.
 */
function loadSession() {
  try {
    const session = JSON.parse(sessionStorage.getItem(STORAGE_KEY));
    if (session && new Date(session.expiresAt) > new Date()) return session;
  } catch {
    /* a corrupt entry is treated as logged out */
  }
  sessionStorage.removeItem(STORAGE_KEY);
  return null;
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(loadSession);
  const [notice, setNotice] = useState(null);

  const clearSession = useCallback((message) => {
    sessionStorage.removeItem(STORAGE_KEY);
    setSession(null);
    setNotice(message ?? null);
  }, []);

  const api = useMemo(
    () =>
      new ApiClient({
        getToken: () => loadSession()?.token ?? null,
        onUnauthorized: (error) => clearSession(error.message),
      }),
    [clearSession],
  );

  const login = useCallback(
    async (loginId, password) => {
      const result = await api.post('/api/auth/login', { login: loginId, password });
      const next = { token: result.token, expiresAt: result.expiresAt, user: result.user };
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      setSession(next);
      setNotice(null);
      return result.user;
    },
    [api],
  );

  const logout = useCallback(async () => {
    try {
      await api.post('/api/auth/logout');
    } catch {
      /* the local session is cleared either way */
    }
    clearSession('You have been logged out.');
  }, [api, clearSession]);

  const updateUser = useCallback((changes) => {
    setSession((current) => {
      if (!current) return current;
      const next = { ...current, user: { ...current.user, ...changes } };
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      return next;
    });
  }, []);

  const value = useMemo(
    () => ({ user: session?.user ?? null, api, login, logout, updateUser, notice, clearNotice: () => setNotice(null) }),
    [session, api, login, logout, updateUser, notice],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>');
  return context;
}

export { AuthContext };
