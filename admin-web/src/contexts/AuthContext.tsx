import { createContext, useContext, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { api } from '@/lib/api';

export type User = {
  id: string;
  email: string;
  full_name: string;
  role: string;
  is_admin: boolean;
  admin_role?: string;
  admin_permissions?: string[];
  is_banned?: boolean;
  ban_reason?: string | null;
  phone?: string;
  kyc_status?: string;
};

type AuthState = {
  user: User | null;
  token: string | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
  hasRole: (...roles: string[]) => boolean;
  hasPermission: (permissionId: string) => boolean;
  canAccess: (permissionId: string, allowedRoles?: string[]) => boolean;
};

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
    let userData = r.data.user;
    if (!userData) {
      const me = await api.get('/api/v1/users/me');
      userData = me.data;
    }
    if (!userData.is_admin) throw new Error('Not an admin account');
    setUser(userData);
  }

  function logout() {
    api.post('/api/v1/users/logout').catch(() => {});
    localStorage.removeItem('phonerent_token');
    localStorage.removeItem('phonerent_refresh');
    localStorage.removeItem('phonerent_user');
    setToken(null);
    setUser(null);
  }

  function hasRole(...roles: string[]): boolean {
    if (!user || !user.is_admin) return false;
    const current = user.admin_role || 'super_admin';
    if (current === 'super_admin') return true;
    return roles.includes(current);
  }

  function hasPermission(permissionId: string): boolean {
    if (!user || !user.is_admin) return false;
    const current = user.admin_role || 'super_admin';
    if (current === 'super_admin') return true;
    const perms = Array.isArray(user.admin_permissions) ? user.admin_permissions : [];
    if (perms.includes('*')) return true;
    return perms.includes(permissionId);
  }

  function canAccess(permissionId: string, allowedRoles?: string[]): boolean {
    if (!user || !user.is_admin) return false;
    const current = user.admin_role || 'super_admin';
    if (current === 'super_admin') return true;

    const perms = Array.isArray(user.admin_permissions) ? user.admin_permissions : [];
    if (perms.includes('*')) return true;

    // If explicit permissions array is set with items, enforce it
    if (perms.length > 0) {
      return perms.includes(permissionId);
    }

    // Fallback: If no custom permissions array exists, fallback to role-based allowance
    if (allowedRoles && allowedRoles.length > 0) {
      return allowedRoles.includes(current);
    }

    return false;
  }

  return (
    <Ctx.Provider value={{ user, token, loading, login, logout, hasRole, hasPermission, canAccess }}>
      {children}
    </Ctx.Provider>
  );
}

export function useAuth() {
  const c = useContext(Ctx);
  if (!c) throw new Error('useAuth outside provider');
  return c;
}
