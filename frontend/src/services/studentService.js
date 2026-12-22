import api from './api';

export const studentService = {
  list: async (params = {}) => {
    const res = await api.get('/students', { params });
    return res.data.data;
  },
  getById: async (id) => {
    const res = await api.get(`/students/${id}`);
    return res.data.data;
  },
  getMe: async () => {
    const res = await api.get('/students/me');
    return res.data.data;
  },
  create: async (payload) => {
    const res = await api.post('/students', payload);
    return res.data.data;
  },
  update: async (id, payload) => {
    const res = await api.put(`/students/${id}`, payload);
    return res.data.data;
  },
  deactivate: async (id) => {
    const res = await api.delete(`/students/${id}`);
    return res.data;
  },
};
