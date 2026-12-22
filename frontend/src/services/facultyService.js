import api from './api';

export const facultyService = {
  list: async (params = {}) => {
    const res = await api.get('/faculty', { params });
    return res.data.data;
  },
  getMe: async () => {
    const res = await api.get('/faculty/me');
    return res.data.data;
  },
  create: async (payload) => {
    const res = await api.post('/faculty', payload);
    return res.data.data;
  },
  update: async (id, payload) => {
    const res = await api.put(`/faculty/${id}`, payload);
    return res.data.data;
  },
};
