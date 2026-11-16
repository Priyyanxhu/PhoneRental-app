import { useEffect, useState } from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard, CheckSquare, Smartphone, Layers,
  FileText, Truck, Wallet, Scale, Users, Settings,
  UserRound, LogOut, MessageSquare, X, Sparkles, BookOpen, ShieldCheck
} from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';

interface SidebarProps {
  mobileOpen?: boolean;
  onClose?: () => void;
}

export function Sidebar({ mobileOpen = false, onClose }: SidebarProps) {
  const { logout, user, canAccess } = useAuth();
  const [stats, setStats] = useState<any>(null);

  useEffect(() => {
    api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
    const interval = setInterval(() => {
      api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
    }, 15000);
    return () => clearInterval(interval);
  }, []);

  const roleMeta: Record<string, { label: string; bg: string; text: string }> = {
    super_admin: { label: 'Super Admin (Full)', bg: 'bg-emerald-500/15', text: 'text-emerald-400 border-emerald-500/30' },
    operations_admin: { label: 'Operations Admin', bg: 'bg-blue-500/15', text: 'text-blue-400 border-blue-500/30' },
    finance_admin: { label: 'Finance Admin', bg: 'bg-purple-500/15', text: 'text-purple-400 border-purple-500/30' },
    support_admin: { label: 'Support Admin', bg: 'bg-amber-500/15', text: 'text-amber-400 border-amber-500/30' },
  };

  const currentRole = user?.admin_role || (user?.is_admin ? 'super_admin' : 'admin');
  const roleInfo = roleMeta[currentRole] || { label: 'Platform Admin', bg: 'bg-slate-800', text: 'text-slate-300 border-slate-700' };

  const items = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, permission: 'dashboard', roles: ['super_admin', 'operations_admin', 'finance_admin', 'support_admin'] },
    {
      to: '/listings/approvals',
      label: 'Box Quality Audits',
      icon: CheckSquare,
      badge: stats?.pending_box_verification,
      badgeColor: 'bg-amber-500 text-slate-900',
      permission: 'audits',
      roles: ['super_admin', 'operations_admin'],
    },
    { to: '/listings', label: 'Device Inventory', icon: Smartphone, permission: 'inventory', roles: ['super_admin', 'operations_admin'] },
    { to: '/catalog', label: 'Master Catalog', icon: Layers, permission: 'catalog', roles: ['super_admin', 'operations_admin'] },
    { to: '/banners', label: 'Home Banners', icon: Sparkles, permission: 'banners', roles: ['super_admin', 'operations_admin'] },
    { to: '/pages', label: 'Dedicated Pages', icon: BookOpen, permission: 'pages', roles: ['super_admin', 'operations_admin'] },
    {
      to: '/contracts',
      label: 'Rental Contracts',
      icon: FileText,
      badge: stats?.active_contracts,
      badgeColor: 'bg-emerald-600/60 text-emerald-100',
      permission: 'contracts',
      roles: ['super_admin', 'operations_admin', 'finance_admin'],
    },
    { to: '/logistics', label: 'Logistics & Tracking', icon: Truck, permission: 'logistics', roles: ['super_admin', 'operations_admin'] },
    { to: '/finance', label: 'Finance & Payouts', icon: Wallet, permission: 'finance', roles: ['super_admin', 'finance_admin'] },
    {
      to: '/disputes',
      label: 'Disputes & Claims',
      icon: Scale,
      badge: stats?.open_disputes,
      badgeColor: 'bg-red-500 text-white',
      permission: 'disputes',
      roles: ['super_admin', 'support_admin'],
    },
    {
      to: '/support',
      label: 'Support & Bot Hub',
      icon: MessageSquare,
      badge: stats?.open_support_tickets || stats?.open_tickets,
      badgeColor: 'bg-emerald-500 text-white',
      permission: 'support',
      roles: ['super_admin', 'support_admin'],
    },
    {
      to: '/users',
      label: 'Users & KYC',
      icon: Users,
      badge: stats?.pending_kyc,
      badgeColor: 'bg-amber-500 text-slate-900',
      permission: 'users_kyc',
      roles: ['super_admin', 'support_admin', 'operations_admin'],
    },
    { to: '/roles', label: 'Admin Roles & Access', icon: ShieldCheck, permission: 'roles_management', roles: ['super_admin'] },
    { to: '/settings', label: 'Platform Rules', icon: Settings, permission: 'settings_rbac', roles: ['super_admin'] },
    { to: '/profile', label: 'Admin Security', icon: UserRound, permission: 'profile', roles: ['super_admin', 'operations_admin', 'finance_admin', 'support_admin'] },
  ];

  const visibleItems = items.filter((it) => {
    if (it.permission === 'profile') return true;
    return canAccess(it.permission, it.roles);
  });

  return (
    <>
      {/* Mobile Backdrop */}
      {mobileOpen && (
        <div
          onClick={onClose}
          className="fixed inset-0 z-40 bg-black/60 backdrop-blur-sm md:hidden"
        />
      )}

      {/* Main Sidebar */}
      <aside
        className={`fixed md:sticky top-0 z-50 md:z-auto w-64 shrink-0 bg-slate-900 text-slate-100 flex flex-col h-screen border-r border-slate-800 transition-transform duration-200 ease-in-out ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
        }`}
      >
        {/* Brand Header */}
        <div className="px-6 py-5 border-b border-slate-800 flex items-center justify-between">
          <div>
            <div className="flex items-center gap-2">
              <span className="w-2.5 h-2.5 rounded-full bg-emerald-400 animate-pulse" />
              <span className="text-lg font-bold text-emerald-400 tracking-tight">PhoneRent</span>
            </div>
            <div className="text-[11px] text-slate-400 uppercase tracking-wider mt-0.5 font-medium">
              Admin Management Hub
            </div>
          </div>
          {/* Mobile close button */}
          <button
            onClick={onClose}
            className="md:hidden p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Nav List */}
        <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
          {visibleItems.map((it) => (
            <NavLink
              key={it.to}
              to={it.to}
              onClick={() => onClose && onClose()}
              className={({ isActive }) =>
                `flex items-center justify-between px-3 py-2 rounded-lg text-xs font-medium transition-colors ${
                  isActive
                    ? 'bg-emerald-600 text-white font-semibold shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <div className="flex items-center gap-3">
                <it.icon className="w-4 h-4 shrink-0" />
                <span>{it.label}</span>
              </div>
              {Boolean(it.badge && it.badge > 0) && (
                <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded-full ${it.badgeColor || 'bg-slate-800 text-slate-300'}`}>
                  {it.badge}
                </span>
              )}
            </NavLink>
          ))}
        </nav>

        {/* Footer Profile & Sign Out */}
        <div className="p-4 border-t border-slate-800 bg-slate-950/40">
          <div className="flex items-center gap-2.5 mb-2">
            <div className="w-8 h-8 rounded-full bg-slate-800 text-emerald-400 font-bold text-xs flex items-center justify-center border border-slate-700">
              {user?.full_name?.charAt(0) || 'A'}
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-xs font-semibold text-white truncate">{user?.full_name || 'Admin'}</div>
              <div className="text-[10px] text-slate-400 truncate">{user?.email}</div>
            </div>
          </div>
          <div className="mb-3">
            <span className={`inline-block text-[10px] font-semibold px-2 py-0.5 rounded border ${roleInfo.bg} ${roleInfo.text}`}>
              {roleInfo.label}
            </span>
          </div>
          <button
            onClick={logout}
            className="w-full flex items-center justify-center gap-2 text-xs py-1.5 rounded-md border border-slate-800 text-slate-300 hover:text-white hover:bg-slate-800 transition-colors"
          >
            <LogOut className="w-3.5 h-3.5" /> Sign Out
          </button>
        </div>
      </aside>
    </>
  );
}
