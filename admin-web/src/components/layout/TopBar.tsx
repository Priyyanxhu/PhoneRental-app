import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Bell, ChevronDown, Command, Menu, Search, ShieldCheck, UserRound, LogOut, CalendarDays } from 'lucide-react';
import { useLocation, useNavigate } from 'react-router-dom';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { useAuth } from '@/contexts/AuthContext';
import { navItems } from '@/lib/navigation';
import { cn } from '@/lib/utils';

interface TopBarProps {
  title: string;
  groupLabel?: string;
  onToggleMenu?: () => void;
}

const quickActions = [
  { key: 'pending_box_verification', label: 'Box audits waiting', route: '/listings/approvals', tone: 'bg-amber-50/50 text-amber-800 border border-amber-200' },
  { key: 'pending_kyc', label: 'KYC submissions', route: '/users', tone: 'bg-blue-50/50 text-blue-800 border border-blue-200' },
  { key: 'open_complaints', label: 'Open complaints', route: '/support?tab=complaints', tone: 'bg-rose-50/50 text-rose-800 border border-rose-200' },
  { key: 'open_disputes', label: 'Open disputes', route: '/disputes', tone: 'bg-orange-50/50 text-orange-800 border border-orange-200' },
  { key: 'open_support_tickets', label: 'Support tickets', route: '/support?tab=chat', tone: 'bg-emerald-50/50 text-emerald-800 border border-emerald-200' },
];

export function TopBar({ title, groupLabel, onToggleMenu }: TopBarProps) {
  const nav = useNavigate();
  const { pathname } = useLocation();
  const { user, logout, canAccess } = useAuth();
  const [stats, setStats] = useState<any>(null);
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [query, setQuery] = useState('');
  const searchRef = useRef<HTMLInputElement>(null);
  const wrapperRef = useRef<HTMLDivElement>(null);

  const loadStats = useCallback(() => {
    return api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
  }, []);

  useEffect(() => {
    void loadStats();
  }, [loadStats]);

  usePoll(loadStats, [], { interval: 20000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.listingUpdated, () => { void loadStats(); }),
      onSyncEvent(SYNC_EVENTS.contractUpdated, () => { void loadStats(); }),
      onSyncEvent(SYNC_EVENTS.paymentUpdated, () => { void loadStats(); }),
      onSyncEvent(SYNC_EVENTS.notificationCreated, () => { void loadStats(); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void loadStats(); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [loadStats]);

  useEffect(() => {
    setNotificationsOpen(false);
    setProfileOpen(false);
    setSearchOpen(false);
  }, [pathname]);

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        setSearchOpen(true);
        setTimeout(() => searchRef.current?.focus(), 30);
      }
    }
    function onPointerDown(event: MouseEvent) {
      if (wrapperRef.current && !wrapperRef.current.contains(event.target as Node)) {
        setNotificationsOpen(false);
        setProfileOpen(false);
      }
    }
    document.addEventListener('keydown', onKey);
    document.addEventListener('mousedown', onPointerDown);
    return () => {
      document.removeEventListener('keydown', onKey);
      document.removeEventListener('mousedown', onPointerDown);
    };
  }, []);

  const pendingCount = quickActions.reduce((sum, action) => sum + Number(stats?.[action.key] || 0), 0);

  const searchable = useMemo(
    () => navItems.filter((item) => item.permission === 'profile' || canAccess(item.permission, item.roles)),
    [canAccess]
  );

  const results = searchable.filter((item) => {
    if (!query.trim()) return true;
    const haystack = `${item.label} ${item.title} ${item.description}`.toLowerCase();
    return haystack.includes(query.trim().toLowerCase());
  });

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/85 backdrop-blur-xl">
      <div className="flex h-16 items-center gap-3 px-4 sm:px-6">
        <button
          onClick={onToggleMenu}
          aria-label="Open navigation menu"
          className="rounded-lg p-2 text-slate-500 transition-all duration-200 hover:bg-slate-100 hover:text-slate-900 focus:outline-none focus:ring-2 focus:ring-emerald-500/40 md:hidden"
        >
          <Menu className="h-5 w-5" />
        </button>

        <div className="min-w-0 flex-1">
          <div className="hidden items-center gap-1.5 text-[10px] font-medium text-slate-400 sm:flex">
            <span>Admin Console</span>
            {groupLabel && <><span>/</span><span>{groupLabel}</span></>}
          </div>
          <h1 className="truncate text-sm font-bold tracking-tight text-slate-900 sm:text-base">{title}</h1>
        </div>

        <button
          onClick={() => {
            setSearchOpen(true);
            setTimeout(() => searchRef.current?.focus(), 30);
          }}
          className="hidden items-center gap-2.5 rounded-xl border border-slate-200 bg-slate-50/80 px-3.5 py-2 text-xs text-slate-500 transition-all duration-200 hover:border-slate-300 hover:bg-white lg:flex"
        >
          <Search className="h-3.5 w-3.5" />
          <span className="w-48 text-left">Search modules…</span>
          <span className="ml-2 inline-flex items-center gap-0.5 rounded border border-slate-200 bg-white px-1.5 py-0.5 text-[10px] font-medium text-slate-400">
            <Command className="h-2.5 w-2.5" /> K
          </span>
        </button>

        <div className="hidden items-center gap-2 rounded-xl border border-slate-200 bg-white px-3 py-2 text-[11px] font-medium text-slate-500 xl:flex">
          <CalendarDays className="h-3.5 w-3.5 text-slate-400" />
          {new Date().toLocaleDateString('en-IN', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' })}
        </div>

        <div ref={wrapperRef} className="flex items-center gap-1.5">
          <span className="hidden items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-[10px] font-semibold text-emerald-700 sm:flex">
            <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-emerald-500" />
            Live
          </span>

          <div className="relative">
            <button
              onClick={() => { setNotificationsOpen((prev) => !prev); setProfileOpen(false); }}
              className="relative rounded-xl p-2 text-slate-500 transition-all duration-200 hover:bg-slate-100 hover:text-slate-900"
              aria-label="Action required"
            >
              <Bell className="h-4 w-4" />
              {pendingCount > 0 && (
                <span className="absolute right-1 top-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-rose-500 px-1 text-[9px] font-bold text-white shadow-md animate-pulse">
                  {pendingCount > 99 ? '99+' : pendingCount}
                </span>
              )}
            </button>

            {notificationsOpen && (
              <div 
                className="absolute right-0 mt-3 w-80 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl animate-slide-up"
                style={{ maxHeight: '400px' }}
              >
                <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                  <div>
                    <div className="text-xs font-bold text-slate-900">Action required</div>
                    <div className="text-[10px] text-slate-500">{pendingCount} items across queues</div>
                  </div>
                  <span className="rounded-full bg-rose-100 px-2 py-0.5 text-[10px] font-bold text-rose-600">{pendingCount}</span>
                </div>
                <div className="max-h-64 overflow-y-auto p-2">
                  {quickActions.map((action) => {
                    const count = Number(stats?.[action.key] || 0);
                    if (!count) return null;
                    return (
                      <button
                        key={action.key}
                        onClick={() => { setNotificationsOpen(false); nav(action.route); }}
                        className={cn(
                          'mb-1 flex w-full items-center justify-between rounded-xl px-3 py-2.5 text-left transition-all duration-200',
                          'hover:shadow-sm',
                          action.tone
                        )}
                      >
                        <span className="text-xs font-semibold">{action.label}</span>
                        <span className={cn('rounded-full border px-2 py-0.5 text-[10px] font-bold', action.tone)}>{count}</span>
                      </button>
                    );
                  })}
                  {pendingCount === 0 && (
                    <div className="px-4 py-8 text-center">
                      <ShieldCheck className="mx-auto mb-2 h-6 w-6 text-emerald-500" />
                      <div className="text-xs font-semibold text-slate-800">All queues are clear</div>
                      <div className="mt-0.5 text-[11px] text-slate-500">Nothing needs your attention right now.</div>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>

          <div className="relative">
            <button
              onClick={() => { setProfileOpen((prev) => !prev); setNotificationsOpen(false); }}
              className="flex items-center gap-2 rounded-xl border border-transparent p-1 pr-2 transition-all duration-200 hover:border-slate-200 hover:bg-slate-50"
            >
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-emerald-500 to-teal-600 text-xs font-bold text-white">
                {(user?.full_name || 'A').charAt(0).toUpperCase()}
              </div>
              <div className="hidden text-left sm:block">
                <div className="max-w-32 truncate text-[11px] font-semibold text-slate-800">{user?.full_name || 'Administrator'}</div>
                <div className="text-[10px] text-slate-500">{user?.admin_role?.replace(/_/g, ' ') || 'super admin'}</div>
              </div>
              <ChevronDown className="h-3.5 w-3.5 text-slate-400" />
            </button>

            {profileOpen && (
              <div className="absolute right-0 mt-2 w-56 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl animate-slide-up">
                <div className="border-b border-slate-100 px-4 py-3">
                  <div className="truncate text-xs font-bold text-slate-900">{user?.full_name}</div>
                  <div className="truncate text-[10px] text-slate-500">{user?.email}</div>
                </div>
                <div className="p-1.5">
                  <button
                    onClick={() => { setProfileOpen(false); nav('/profile'); }}
                    className="flex w-full items-center gap-2 rounded-lg px-3 py-2.5 text-xs font-medium text-slate-600 transition-all duration-200 hover:bg-slate-50 hover:text-slate-900"
                  >
                    <UserRound className="h-3.5 w-3.5" /> Security & profile
                  </button>
                  <button
                    onClick={() => { setProfileOpen(false); nav('/roles'); }}
                    className="flex w-full items-center gap-2 rounded-lg px-3 py-2.5 text-xs font-medium text-slate-600 transition-all duration-200 hover:bg-slate-50 hover:text-slate-900"
                  >
                    <ShieldCheck className="h-3.5 w-3.5" /> Role & access
                  </button>
                  <button
                    onClick={logout}
                    className="flex w-full items-center gap-2 rounded-lg px-3 py-2.5 text-xs font-medium text-rose-600 transition-all duration-200 hover:bg-rose-50"
                  >
                    <LogOut className="h-3.5 w-3.5" /> Sign out
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>

      {searchOpen && (
        <div className="fixed inset-0 z-50 flex items-start justify-center px-4 pt-24">
          <div className="absolute inset-0 bg-slate-950/40 backdrop-blur-sm" onClick={() => setSearchOpen(false)} />
          <div className="relative w-full max-w-xl overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl animate-slide-up">
            <div className="flex items-center gap-3 border-b border-slate-100 px-4 py-3">
              <Search className="h-4 w-4 text-slate-400" />
              <input
                ref={searchRef}
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Jump to a module — dashboard, KYC, payouts, audits…"
                className="h-8 flex-1 bg-transparent text-sm text-slate-800 outline-none placeholder:text-slate-400"
              />
              <button 
                onClick={() => setSearchOpen(false)}
                className="rounded border border-slate-200 px-1.5 py-0.5 text-[10px] font-medium text-slate-400 transition-all duration-200 hover:bg-slate-100"
              >
                ESC
              </button>
            </div>
            <div className="max-h-80 overflow-y-auto p-2">
              {results.map((item) => (
                <button
                  key={item.to}
                  onClick={() => { setSearchOpen(false); setQuery(''); nav(item.to); }}
                  className="flex w-full items-start gap-3 rounded-xl px-3 py-2.5 text-left transition-all duration-200 hover:bg-slate-50"
                >
                  <div className="mt-0.5 rounded-lg bg-emerald-100 p-1.5 text-emerald-600">
                    <item.icon className="h-3.5 w-3.5" />
                  </div>
                  <div className="min-w-0">
                    <div className="text-xs font-semibold text-slate-900">{item.label}</div>
                    <div className="truncate text-[11px] text-slate-500">{item.description}</div>
                  </div>
                </button>
              ))}
              {results.length === 0 && (
                <div className="px-4 py-10 text-center text-xs text-slate-500">No module matches "{query}".</div>
              )}
            </div>
          </div>
        </div>
      )}
    </header>
  );
}