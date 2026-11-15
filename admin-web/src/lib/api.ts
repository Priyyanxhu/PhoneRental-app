import axios from 'axios';

const envUrl = (import.meta.env.VITE_API_URL as string | undefined)?.trim();
const isDev = import.meta.env.DEV;

// In production, when served from same host (e.g. Render at /admin), use origin.
// In dev with Vite port 5173, use localhost:4000.
const base = (!isDev && typeof window !== 'undefined' && (!envUrl || envUrl.includes('localhost')))
  ? window.location.origin
  : (envUrl || (typeof window !== 'undefined' && window.location.port === '5173' ? 'http://localhost:4000' : ''));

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
