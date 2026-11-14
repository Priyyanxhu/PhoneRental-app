import axios from 'axios';

const base = (import.meta.env.VITE_API_URL as string) || 
  (typeof window !== 'undefined' ? (window.location.port === '5173' ? 'http://localhost:4000' : window.location.origin) : 'http://localhost:4000');

export const api = axios.create({ baseURL: base });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('phonerent_token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (r) => r,
  (err) => {
    if (err?.response?.status === 401) {
      localStorage.removeItem('phonerent_token');
      localStorage.removeItem('phonerent_user');
      if (typeof window !== 'undefined' && !window.location.pathname.includes('/login')) {
        window.location.href = '/admin/login';
      }
    }
    return Promise.reject(err);
  }
);

export const API_BASE = base;
