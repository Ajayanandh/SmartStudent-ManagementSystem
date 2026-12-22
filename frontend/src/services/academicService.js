import api from './api';

export const departmentService = {
  list: async (params = {}) => {
    const res = await api.get('/departments', { params });
    return res.data.data;
  },
  create: async (payload) => {
    const res = await api.post('/departments', payload);
    return res.data.data;
  },
  update: async (id, payload) => {
    const res = await api.put(`/departments/${id}`, payload);
    return res.data.data;
  },
  remove: async (id) => {
    await api.delete(`/departments/${id}`);
  },
};

export const courseService = {
  list: async (params = {}) => {
    const res = await api.get('/courses', { params });
    return res.data.data;
  },
  create: async (payload) => {
    const res = await api.post('/courses', payload);
    return res.data.data;
  },
  listOfferings: async () => {
    const res = await api.get('/courses/offerings');
    return res.data.data;
  },
  createOffering: async (payload) => {
    const res = await api.post('/courses/offerings', payload);
    return res.data.data;
  },
  enrollStudent: async (payload) => {
    const res = await api.post('/courses/enrollments', payload);
    return res.data.data;
  },
  listStudentEnrollments: async (studentId) => {
    const res = await api.get(`/courses/enrollments/student/${studentId}`);
    return res.data.data;
  },
};
