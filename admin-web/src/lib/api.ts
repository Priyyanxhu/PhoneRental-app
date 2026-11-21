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
    // On production deployments (Render, Railway, VPS), use same origin so the server
    // serves or reverse-proxies /api without any browser CORS or cross-origin restrictions.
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

let isRefreshing = false;
type RefreshQueueItem = (token: string | null) => void;
let refreshQueue: RefreshQueueItem[] = [];

api.interceptors.response.use(
  (r) => r,
  async (err) => {
    const original = err.config;
    if (err?.response?.status === 401 && !original._retry) {
      const refreshToken = localStorage.getItem('phonerent_refresh');
      if (!refreshToken) {
        localStorage.removeItem('phonerent_token');
        localStorage.removeItem('phonerent_user');
        if (typeof window !== 'undefined' && !window.location.pathname.includes('/login')) {
          const loginPath = window.location.pathname.startsWith('/admin') ? '/admin/login' : '/login';
          window.location.href = loginPath;
        }
        return Promise.reject(err);
      }

      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          refreshQueue.push((token) => {
            if (token) {
              original.headers.Authorization = `Bearer ${token}`;
              resolve(api(original));
            } else {
              reject(err);
            }
          });
        });
      }

      original._retry = true;
      isRefreshing = true;

      try {
        const r = await api.post('/api/v1/users/refresh', { refresh: refreshToken });
        const newToken = r.data.token;
        const newRefresh = r.data.refresh || refreshToken;
        localStorage.setItem('phonerent_token', newToken);
        localStorage.setItem('phonerent_refresh', newRefresh);
        api.defaults.headers.common.Authorization = `Bearer ${newToken}`;

        refreshQueue.forEach((cb) => cb(newToken));
        refreshQueue = [];

        original.headers.Authorization = `Bearer ${newToken}`;
        return api(original);
      } catch (e) {
        refreshQueue.forEach((cb) => cb(null));
        refreshQueue = [];
        localStorage.removeItem('phonerent_token');
        localStorage.removeItem('phonerent_user');
        localStorage.removeItem('phonerent_refresh');
        if (typeof window !== 'undefined' && !window.location.pathname.includes('/login')) {
          const loginPath = window.location.pathname.startsWith('/admin') ? '/admin/login' : '/login';
          window.location.href = loginPath;
        }
        return Promise.reject(e);
      } finally {
        isRefreshing = false;
      }
    }
    return Promise.reject(err);
  }
);

export const API_BASE = base;
