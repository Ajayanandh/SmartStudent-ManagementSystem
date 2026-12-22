import api, { clearAuthTokens, getStoredTokens, saveAuthTokens } from './api';

export const authService = {
  login: async (usernameOrEmail, password) => {
    const res = await api.post('/auth/login', { usernameOrEmail, password });
    const data = res.data.data;
    await saveAuthTokens(data.accessToken, data.refreshToken);
    return data.user;
  },

  me: async () => {
    const res = await api.get('/auth/me');
    return res.data.data;
  },

  logout: async () => {
    try {
      const tokens = await getStoredTokens();
      if (tokens?.refreshToken) {
        await api.post('/auth/logout', { refreshToken: tokens.refreshToken });
      }
    } finally {
      await clearAuthTokens();
    }
  },

  forgotPassword: async (email) => {
    const res = await api.post('/auth/forgot-password', { email });
    return res.data;
  },

  resetPassword: async (token, newPassword) => {
    const res = await api.post('/auth/reset-password', { token, newPassword });
    return res.data;
  },
};
