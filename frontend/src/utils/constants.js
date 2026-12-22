export const APP_NAME = 'Smart Student Management System';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ||
  (typeof window !== 'undefined' && window.location.protocol === 'file:'
    ? 'http://localhost:8080/api'
    : '/api');
