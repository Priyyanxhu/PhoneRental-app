import axios from 'axios';

function getApiBaseUrl(): string {
  const envUrl = (import.meta.env.VITE_API_URL as string | undefined)?.trim();
  if (envUrl) {
    const formatted = envUrl.startsWith('http://') || envUrl.startsWith('https://')
      ? envUrl
      : `https://${envUrl}`;
    return formatted.replace(/\/+$/, '');
  }

  if (typeof window !== 'undefined') {
    if (window.location.port === '5173') {
      return 'http://localhost:4000';
    }
    if (window.location.hostname.includes('render.com')) {
      return 'https://phonerent-api.onrender.com';
    }
    return window.location.origin;
  }

  return 'http://localhost:4000';
}

const base = getApiBaseUrl();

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
        const loginPath = window.location.pathname.startsWith('/admin') ? '/admin/login' : '/login';
        window.location.href = loginPath;
      }
    }
    return Promise.reject(err);
  }
);

export const API_BASE = base;
