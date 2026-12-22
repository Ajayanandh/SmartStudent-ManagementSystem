import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

let accessTokenMemory = null;
let refreshTokenMemory = null;
let refreshPromise = null;
let onUnauthorizedCallback = null;

export const setUnauthorizedHandler = (handler) => {
  onUnauthorizedCallback = handler;
};

export const getStoredTokens = async () => {
  if (accessTokenMemory && refreshTokenMemory) {
    return { accessToken: accessTokenMemory, refreshToken: refreshTokenMemory };
  }
  if (window.electronAPI?.loadTokens) {
    const loaded = await window.electronAPI.loadTokens();
    if (loaded?.accessToken && loaded?.refreshToken) {
      accessTokenMemory = loaded.accessToken;
      refreshTokenMemory = loaded.refreshToken;
      return loaded;
    }
  }
  return null;
};

export const saveAuthTokens = async (accessToken, refreshToken) => {
  accessTokenMemory = accessToken;
  refreshTokenMemory = refreshToken;
  if (window.electronAPI?.saveTokens) {
    await window.electronAPI.saveTokens({ accessToken, refreshToken });
  }
};

export const clearAuthTokens = async () => {
  accessTokenMemory = null;
  refreshTokenMemory = null;
  if (window.electronAPI?.clearTokens) {
    await window.electronAPI.clearTokens();
  }
};

const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use(async (config) => {
  if (!accessTokenMemory) {
    await getStoredTokens();
  }
  if (accessTokenMemory) {
    config.headers.Authorization = `Bearer ${accessTokenMemory}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const status = error.response?.status;

    if (
      status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !originalRequest.url?.includes('/auth/login') &&
      !originalRequest.url?.includes('/auth/refresh')
    ) {
      originalRequest._retry = true;
      try {
        if (!refreshPromise) {
          refreshPromise = (async () => {
            const tokens = await getStoredTokens();
            if (!tokens?.refreshToken) {
              throw new Error('No refresh token available');
            }
            const res = await axios.post(`${API_BASE_URL}/auth/refresh`, {
              refreshToken: tokens.refreshToken,
            });
            const data = res.data?.data;
            await saveAuthTokens(data.accessToken, data.refreshToken);
            return data.accessToken;
          })();
        }
        const newAccessToken = await refreshPromise;
        refreshPromise = null;
        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        refreshPromise = null;
        await clearAuthTokens();
        if (onUnauthorizedCallback) {
          onUnauthorizedCallback();
        }
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);

export const extractApiError = (error) => {
  if (!error.response) {
    return 'Cannot reach backend server. Ensure Spring Boot is running on port 8080.';
  }
  const data = error.response.data;
  if (data?.errors && typeof data.errors === 'object') {
    const first = Object.values(data.errors)[0];
    if (first) return String(first);
  }
  return data?.message || 'Request failed';
};

export default api;
