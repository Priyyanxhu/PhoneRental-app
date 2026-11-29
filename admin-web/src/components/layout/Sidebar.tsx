import { useCallback, useEffect, useState, useRef } from 'react';
import { NavLink } from 'react-router-dom';
import { ChevronsLeft, ChevronsRight, LogOut, Phone, X } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { navGroups } from '@/lib/navigation';
import { cn } from '@/lib/utils';

interface SidebarProps {
  mobileOpen?: boolean;
  onClose?: () => void;
}

const badgeTones: Record<string, string> = {
  amber: 'bg-amber-500/90 text-slate-950',
  red: 'bg-rose-500/90 text-white',
  emerald: 'bg-emerald-500/90 text-white',
  blue: 'bg-blue-500/90 text-white',
  violet: 'bg-violet-500/90 text-white',
};

export function Sidebar({ mobileOpen = false, onClose }: SidebarProps) {
  const { logout, user, canAccess } = useAuth();
  const [stats, setStats] = useState<any>(null);
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem('phonerent_sidebar_collapsed') === '1');
  const sidebarRef = useRef<HTMLDivElement>(null);

  const load = useCallback(() => {
    return api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  usePoll(load, [], { interval: 20000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.listingUpdated, () => { void load(); }),
      onSyncEvent(SYNC_EVENTS.contractUpdated, () => { void load(); }),
      onSyncEvent(SYNC_EVENTS.paymentUpdated, () => { void load(); }),
      onSyncEvent(SYNC_EVENTS.notificationCreated, () => { void load(); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void load(); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [load]);

  useEffect(() => {
    localStorage.setItem('phonerent_sidebar_collapsed', collapsed ? '1' : '0');
  }, [collapsed]);

  const roleMeta: Record<string, { label: string; className: string }> = {
    super_admin: { label: 'Super Admin', className: 'border-emerald-400/30 bg-emerald-400/10 text-emerald-300' },
    operations_admin: { label: 'Operations', className: 'border-blue-400/30 bg-blue-400/10 text-blue-300' },
    finance_admin: { label: 'Finance', className: 'border-violet-400/30 bg-violet-400/10 text-violet-300' },
    support_admin: { label: 'Support', className: 'border-amber-400/30 bg-amber-400/10 text-amber-300' },
  };

  const currentRole = user?.admin_role || (user?.is_admin ? 'super_admin' : 'admin');
  const roleInfo = roleMeta[currentRole] || { label: 'Platform Admin', className: 'border-slate-700 bg-slate-800 text-slate-300' };

  const visibleGroups = navGroups
    .map((group) => ({
      ...group,
      items: group.items.filter((item) => item.permission === 'profile' || canAccess(item.permission, item.roles)),
    }))
    .filter((group) => group.items.length > 0);

  const isCompact = collapsed && !mobileOpen;

  return (
    <>
      {mobileOpen && (
        <div 
          onClick={onClose} 
          className="fixed inset-0 z-40 bg-slate-950/60 backdrop-blur-sm md:hidden"
          role="button"
          tabIndex={0}
          onKeyDown={(e) => e.key === 'Escape' && onClose?.()}
        />
      )}

      <aside
        ref={sidebarRef}
        className={cn(
          'fixed md:sticky top-0 z-50 md:z-auto flex h-screen shrink-0 flex-col border-r border-slate-800/60 bg-slate-950 text-slate-100 transition-all duration-300 ease-out',
          mobileOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0',
          isCompact ? 'w-[78px]' : 'w-72'
        )}
      >
        <div className={cn('flex items-center gap-3 border-b border-slate-800/60 px-5 py-5', isCompact && 'justify-center px-3')}>
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-emerald-400 to-teal-600 text-sm font-black text-slate-950 shadow-lg shadow-emerald-500/20 animate-pulse">
            PR
          </div>
          {!isCompact && (
            <div className="min-w-0 flex-1">
              <div className="text-base font-bold tracking-tight text-white">PhoneRent</div>
              <div className="text-[10px] font-medium uppercase tracking-[0.16em] text-slate-500">Admin Console</div>
            </div>
          )}
          <button
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white md:hidden focus:outline-none focus:ring-2 focus:ring-emerald-500/40"
            aria-label="Close navigation"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <nav className="flex-1 space-y-1.5 overflow-y-auto px-3 py-4">
          {visibleGroups.map((group) => (
            <div key={group.label} className="space-y-0.5">
              {!isCompact && (
                <div className="px-3 pb-1.5 text-[10px] font-bold uppercase tracking-[0.18em] text-slate-600">
                  {group.label}
                </div>
              )}
              {group.items.map((item) => {
                const badge = item.badgeKey === 'open_support_total'
                  ? Number(stats?.open_support_tickets || 0) + Number(stats?.open_complaints || 0)
                  : item.badgeKey
                    ? Number(stats?.[item.badgeKey] || 0)
                    : 0;
                const isCriticalOverdue = item.to === '/lender-rents' && Number(stats?.overdue_lender_rents || 0) > 0;

                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={onClose}
                    title={isCompact ? item.label : undefined}
                    className={({ isActive }) =>
                      cn(
                        'group relative flex items-center gap-3 rounded-xl px-3 py-2 text-xs font-medium transition-all duration-200',
                        isCompact && 'justify-center px-2',
                        isActive && !isCriticalOverdue && 'bg-emerald-500/10',
                        isCriticalOverdue
                          ? 'bg-gradient-to-r from-rose-600/30 via-red-500/20 to-rose-950/40 text-rose-100 ring-2 ring-rose-500/80 border border-rose-500/50 shadow-md shadow-rose-950/30 animate-pulse font-bold'
                          : isActive
                            ? 'bg-gradient-to-r from-emerald-500/20 to-emerald-500/5 text-white ring-1 ring-inset ring-emerald-400/20'
                            : 'text-slate-400 hover:bg-slate-900 hover:text-slate-100'
                      )
                    }
                  >
                    {({ isActive }) => (
                      <>
                        {isActive && !isCriticalOverdue && <span className="absolute left-0 top-1/2 h-5 w-0.5 -translate-y-1/2 rounded-r bg-emerald-400" />}
                        {isCriticalOverdue && <span className="absolute left-0 top-1/2 h-5 w-1 -translate-y-1/2 rounded-r bg-rose-500 animate-pulse" />}
                        <item.icon className={cn('h-4 w-4 shrink-0 transition-colors', isCriticalOverdue ? 'text-rose-400' : isActive ? 'text-emerald-400' : 'text-slate-500 group-hover:text-slate-300')} />
                        {!isCompact && (
                          <span className={cn('flex-1 truncate', isCriticalOverdue && 'text-rose-100 font-bold')}>{item.label}</span>
                        )}
                        {!isCompact && isCriticalOverdue && (
                          <span className="rounded-full px-2 py-0.5 text-[10px] font-extrabold bg-rose-600 text-white ring-2 ring-rose-400/80 shadow-xs animate-bounce">
                            {badge > 0 ? `${badge} DUE` : 'DUE'}
                          </span>
                        )}
                        {!isCompact && !isCriticalOverdue && badge > 0 && (
                          <span className={cn('inline-flex items-center justify-center rounded-full px-1.5 py-0.5 text-[10px] font-bold', badgeTones[item.badgeTone || 'emerald'])}>
                            {badge > 99 ? '99+' : badge}
                          </span>
                        )}
                        {isCompact && isCriticalOverdue && (
                          <span className="absolute right-1.5 top-1.5 h-3 w-3 rounded-full bg-rose-500 ring-2 ring-rose-300 animate-ping" />
                        )}
                        {isCompact && !isCriticalOverdue && badge > 0 && (
                          <span className="absolute right-2 top-2 h-1.5 w-1.5 rounded-full bg-rose-400" />
                        )}
                      </>
                    )}
                  </NavLink>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="border-t border-slate-800/60 p-3">
          {!isCompact && (
            <div className="mb-3 rounded-xl border border-slate-800 bg-slate-900/60 p-3">
              <div className="flex items-center gap-2.5">
                <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-slate-800 text-xs font-bold text-emerald-400">
                  {(user?.full_name || 'A').charAt(0).toUpperCase()}
                </div>
                <div className="min-w-0 flex-1">
                  <div className="truncate text-xs font-semibold text-white">{user?.full_name || 'Administrator'}</div>
                  <div className="truncate text-[10px] text-slate-500">{user?.email}</div>
                </div>
              </div>
              <div className="mt-2 flex items-center justify-between">
                <span className={cn('rounded-full border px-2 py-0.5 text-[10px] font-semibold', roleInfo.className)}>
                  {roleInfo.label}
                </span>
                <span className="inline-flex items-center gap-1 text-[10px] text-slate-500">
                  <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" /> Online
                </span>
              </div>
            </div>
          )}

          <div className={cn('flex items-center gap-1', isCompact ? 'flex-col' : '')}>
            <button
              onClick={logout}
              className={cn(
                'flex flex-1 items-center justify-center gap-2 rounded-lg border border-slate-800 py-2 text-xs font-medium text-slate-400 transition-all duration-200 hover:border-slate-700 hover:bg-slate-900 hover:text-white focus:outline-none focus:ring-2 focus:ring-emerald-500/40',
                isCompact && 'w-full flex-none'
              )}
              title="Sign out"
            >
              <LogOut className="h-3.5 w-3.5" />
              {!isCompact && 'Sign out'}
            </button>
            <button
              onClick={() => setCollapsed((prev) => !prev)}
              className="hidden rounded-lg border border-slate-800 p-2 text-slate-500 transition-all duration-200 hover:bg-slate-900 hover:text-white md:flex focus:outline-none focus:ring-2 focus:ring-emerald-500/40"
              title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            >
              {collapsed ? <ChevronsRight className="h-3.5 w-3.5" /> : <ChevronsLeft className="h-3.5 w-3.5" />}
            </button>
          </div>

          {!isCompact && (
            <div className="mt-3 flex items-center justify-between text-[10px] text-slate-600">
              <span className="font-medium">PhoneRent OS</span>
              <span className="inline-flex items-center gap-1"><Phone className="h-3 w-3" /> v2.0</span>
            </div>
          )}
        </div>
      </aside>
    </>
  );
}
