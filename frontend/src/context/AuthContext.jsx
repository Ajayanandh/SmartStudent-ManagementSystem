import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authService } from '../services/authService';
import { clearAuthTokens, getStoredTokens, setUnauthorizedHandler } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const handleForceLogout = useCallback(async () => {
    await clearAuthTokens();
    setUser(null);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(handleForceLogout);

    let mounted = true;
    (async () => {
      try {
        const tokens = await getStoredTokens();
        if (tokens?.accessToken) {
          const me = await authService.me();
          if (mounted) setUser(me);
        }
      } catch {
        await clearAuthTokens();
        if (mounted) setUser(null);
      } finally {
        if (mounted) setLoading(false);
      }
    })();

    return () => {
      mounted = false;
    };
  }, [handleForceLogout]);

  const login = async (usernameOrEmail, password) => {
    const loggedInUser = await authService.login(usernameOrEmail, password);
    setUser(loggedInUser);
    return loggedInUser;
  };

  const logout = async () => {
    await authService.logout();
    setUser(null);
  };

  const primaryRole = user?.roles?.[0] || null;

  return (
    <AuthContext.Provider value={{ user, primaryRole, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
};
