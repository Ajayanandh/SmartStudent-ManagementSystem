import axios from 'axios';
import { API_BASE_URL } from '../utils/constants';

const ACCESS_TOKEN_KEY = 'ssms_access_token';
const REFRESH_TOKEN_KEY = 'ssms_refresh_token';

export const tokenStorage = {
  getAccessToken: () => localStorage.getItem(ACCESS_TOKEN_KEY),
  getRefreshToken: () => localStorage.getItem(REFRESH_TOKEN_KEY),
  setTokens: (accessToken, refreshToken) => {
    if (accessToken) localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
    if (refreshToken) localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  },
  clear: () => {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
  },
};

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = tokenStorage.getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let refreshPromise = null;

apiClient.interceptors.response.use(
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
      const refreshToken = tokenStorage.getRefreshToken();
      if (!refreshToken) {
        tokenStorage.clear();
        return Promise.reject(error);
      }

      originalRequest._retry = true;
      try {
        if (!refreshPromise) {
          refreshPromise = axios
            .post(`${API_BASE_URL}/auth/refresh`, { refreshToken })
            .then((res) => {
              const data = res.data?.data;
              tokenStorage.setTokens(data?.accessToken, data?.refreshToken);
              return data?.accessToken;
            })
            .finally(() => {
              refreshPromise = null;
            });
        }
        const newAccessToken = await refreshPromise;
        if (newAccessToken) {
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
          return apiClient(originalRequest);
        }
      } catch (refreshErr) {
        tokenStorage.clear();
        window.dispatchEvent(new Event('ssms:auth-expired'));
        return Promise.reject(refreshErr);
      }
    }

    return Promise.reject(error);
  }
);

export const fetchHealthStatus = async () => {
  const response = await apiClient.get('/health');
  return response.data;
};

export const authApi = {
  login: async (usernameOrEmail, password) => {
    const res = await apiClient.post('/auth/login', { usernameOrEmail, password });
    return res.data.data;
  },
  logout: async (refreshToken) => {
    const res = await apiClient.post('/auth/logout', { refreshToken });
    return res.data;
  },
  me: async () => {
    const res = await apiClient.get('/auth/me');
    return res.data.data;
  },
};

export const dashboardApi = {
  getSummary: async () => {
    const res = await apiClient.get('/dashboard/summary');
    return res.data.data;
  },
};

export const departmentsApi = {
  list: async (params = {}) => {
    const res = await apiClient.get('/departments', { params });
    return res.data.data;
  },
  create: async (payload) => {
    const res = await apiClient.post('/departments', payload);
    return res.data.data;
  },
};

export const studentsApi = {
  list: async (params = {}) => {
    const res = await apiClient.get('/students', { params });
    return res.data.data;
  },
  me: async () => {
    const res = await apiClient.get('/students/me');
    return res.data.data;
  },
  create: async (payload) => {
    const res = await apiClient.post('/students', payload);
    return res.data.data;
  },
};

export const facultyApi = {
  list: async (params = {}) => {
    const res = await apiClient.get('/faculty', { params });
    return res.data.data;
  },
  me: async () => {
    const res = await apiClient.get('/faculty/me');
    return res.data.data;
  },
};

export const coursesApi = {
  list: async (params = {}) => {
    const res = await apiClient.get('/courses', { params });
    return res.data.data;
  },
  listOfferings: async () => {
    const res = await apiClient.get('/courses/offerings');
    return res.data.data;
  },
};

export const attendanceApi = {
  getStudentSummary: async (studentId) => {
    const res = await apiClient.get(`/attendance/student/${studentId}/summary`);
    return res.data.data;
  },
};

export const academicApi = {
  listAssessments: async (courseOfferingId) => {
    const res = await apiClient.get('/assessments', {
      params: courseOfferingId ? { courseOfferingId } : {},
    });
    return res.data.data;
  },
  getStudentPerformance: async (studentId) => {
    const res = await apiClient.get(`/marks/student/${studentId}`);
    return res.data.data;
  },
};

export const notificationsApi = {
  list: async () => {
    const res = await apiClient.get('/notifications');
    return res.data.data;
  },
  unreadCount: async () => {
    const res = await apiClient.get('/notifications/unread-count');
    return res.data.data?.unreadCount ?? 0;
  },
  markRead: async (id) => {
    const res = await apiClient.put(`/notifications/${id}/read`);
    return res.data.data;
  },
  markAllRead: async () => {
    const res = await apiClient.put('/notifications/read-all');
    return res.data.data;
  },
};

export default apiClient;
