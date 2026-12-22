import api from './api';

export const attendanceService = {
  filter: async (params = {}) => {
    const res = await api.get('/attendance', { params });
    return res.data.data;
  },
  createSession: async (payload) => {
    const res = await api.post('/attendance/sessions', payload);
    return res.data.data;
  },
  markRecord: async (payload) => {
    const res = await api.post('/attendance/records', payload);
    return res.data.data;
  },
  getStudentAttendance: async (studentId) => {
    const res = await api.get(`/attendance/student/${studentId}`);
    return res.data.data;
  },
  getStudentSummary: async (studentId) => {
    const res = await api.get(`/attendance/student/${studentId}/summary`);
    return res.data.data;
  },
};
