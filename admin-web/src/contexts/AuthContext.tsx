import { createContext, useContext, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { api } from '@/lib/api';

export type User = { id: string; email: string; full_name: string; role: string; is_admin: boolean; phone?: string; kyc_status?: string };

type AuthState = { user: User | null; token: string | null; loading: boolean; login: (email: string, password: string) => Promise<void>; logout: () => void };

const Ctx = createContext<AuthState | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(localStorage.getItem('phonerent_token'));
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const t = localStorage.getItem('phonerent_token');
    if (!t) { setLoading(false); return; }
    api.get('/api/v1/users/me').then((r) => { setUser(r.data); }).catch(() => { localStorage.removeItem('phonerent_token'); }).finally(() => setLoading(false));
  }, []);

  async function login(email: string, password: string) {
    const r = await api.post('/api/v1/users/login', { email, password });
    const tok = r.data.token;
    localStorage.setItem('phonerent_token', tok);
    if (r.data.refresh) localStorage.setItem('phonerent_refresh', r.data.refresh);
    setToken(tok);
    const me = await api.get('/api/v1/users/me');
    if (!me.data.is_admin) throw new Error('Not an admin account');
    setUser(me.data);
  }

  function logout() {
    api.post('/api/v1/users/logout').catch(() => {});
    localStorage.removeItem('phonerent_token');
    localStorage.removeItem('phonerent_refresh');
    localStorage.removeItem('phonerent_user');
    setToken(null);
    setUser(null);
  }

  return <Ctx.Provider value={{ user, token, loading, login, logout }}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const c = useContext(Ctx);
  if (!c) throw new Error('useAuth outside provider');
  return c;
}
