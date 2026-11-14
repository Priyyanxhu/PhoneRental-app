import { useEffect, useState } from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard, CheckSquare, Smartphone, Layers,
  FileText, Truck, Wallet, Scale, Users, Settings,
  UserRound, LogOut, MessageSquare
} from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';

export function Sidebar() {
  const { logout, user } = useAuth();
  const [stats, setStats] = useState<any>(null);

  useEffect(() => {
    api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
    const interval = setInterval(() => {
      api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
    }, 15000);
    return () => clearInterval(interval);
  }, []);

  const items = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    {
      to: '/listings/approvals',
      label: 'Box Quality Audits',
      icon: CheckSquare,
      badge: stats?.pending_box_verification,
      badgeColor: 'bg-amber-500 text-slate-900',
    },
    { to: '/listings', label: 'Device Inventory', icon: Smartphone },
    { to: '/catalog', label: 'Master Catalog', icon: Layers },
    {
      to: '/contracts',
      label: 'Rental Contracts',
      icon: FileText,
      badge: stats?.active_contracts,
      badgeColor: 'bg-emerald-600/60 text-emerald-100',
    },
    { to: '/logistics', label: 'Logistics & Tracking', icon: Truck },
    { to: '/finance', label: 'Finance & Payouts', icon: Wallet },
    {
      to: '/disputes',
      label: 'Disputes & Claims',
      icon: Scale,
      badge: stats?.open_disputes,
      badgeColor: 'bg-red-500 text-white',
    },
    {
      to: '/support',
      label: 'Support & Bot Hub',
      icon: MessageSquare,
      badge: stats?.open_support_tickets || stats?.open_tickets,
      badgeColor: 'bg-emerald-500 text-white',
    },
    {
      to: '/users',
      label: 'Users & KYC',
      icon: Users,
      badge: stats?.pending_kyc,
      badgeColor: 'bg-amber-500 text-slate-900',
    },
    { to: '/settings', label: 'Platform Settings', icon: Settings },
    { to: '/profile', label: 'Admin Security', icon: UserRound },
  ];

  return (
    <aside className="w-64 shrink-0 bg-slate-900 text-slate-100 flex flex-col h-screen border-r border-slate-800">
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
      </div>

      {/* Nav List */}
      <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
        {items.map((it) => (
          <NavLink
            key={it.to}
            to={it.to}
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
        <div className="flex items-center gap-2.5 mb-3">
          <div className="w-8 h-8 rounded-full bg-slate-800 text-emerald-400 font-bold text-xs flex items-center justify-center border border-slate-700">
            {user?.full_name?.charAt(0) || 'A'}
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-white truncate">{user?.full_name || 'Admin'}</div>
            <div className="text-[10px] text-slate-400 truncate">{user?.email}</div>
          </div>
        </div>
        <button
          onClick={logout}
          className="w-full flex items-center justify-center gap-2 text-xs py-1.5 rounded-md border border-slate-800 text-slate-300 hover:text-white hover:bg-slate-800 transition-colors"
        >
          <LogOut className="w-3.5 h-3.5" /> Sign Out
        </button>
      </div>
    </aside>
  );
}
