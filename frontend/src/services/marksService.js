import api from './api';

export const marksService = {
  listAssessments: async (courseOfferingId) => {
    const res = await api.get('/assessments', { params: courseOfferingId ? { courseOfferingId } : {} });
    return res.data.data;
  },
  createAssessment: async (payload) => {
    const res = await api.post('/assessments', payload);
    return res.data.data;
  },
  listMarks: async (params = {}) => {
    const res = await api.get('/marks', { params });
    return res.data.data;
  },
  enterMark: async (payload) => {
    const res = await api.post('/marks', payload);
    return res.data.data;
  },
  getStudentPerformance: async (studentId) => {
    const res = await api.get(`/marks/student/${studentId}/performance`);
    return res.data.data;
  },
};

export const notificationService = {
  list: async () => {
    const res = await api.get('/notifications');
    return res.data.data;
  },
  unreadCount: async () => {
    const res = await api.get('/notifications/unread-count');
    return res.data.data?.unreadCount ?? 0;
  },
  create: async (payload) => {
    const res = await api.post('/notifications', payload);
    return res.data.data;
  },
  markRead: async (id) => {
    const res = await api.put(`/notifications/${id}/read`);
    return res.data.data;
  },
  markAllRead: async () => {
    const res = await api.put('/notifications/read-all');
    return res.data.data;
  },
};

export const dashboardService = {
  getSummary: async () => {
    const res = await api.get('/dashboard/summary');
    return res.data.data;
  },
};
