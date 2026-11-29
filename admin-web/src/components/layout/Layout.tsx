import { useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { Sidebar } from './Sidebar';
import { TopBar } from './TopBar';
import { findNavItem, navGroups } from '@/lib/navigation';

export function Layout() {
  const { pathname } = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const item = findNavItem(pathname);
  const group = navGroups.find((candidate) => candidate.items.some((entry) => entry.to === item?.to));

  return (
    <div className="flex min-h-screen bg-slate-50/50">
      <Sidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
      <div className="flex min-w-0 flex-1 flex-col">
        <TopBar
          title={item?.title || 'PhoneRent Admin Portal'}
          groupLabel={group?.label}
          onToggleMenu={() => setMobileMenuOpen(true)}
        />
        <main className="relative flex-1 overflow-x-hidden">
          <div className="pointer-events-none absolute inset-x-0 top-0 h-72 bg-hero-glow" />
          <div className="relative mx-auto w-full max-w-[1600px] p-4 sm:p-6">
            <div className="rounded-2xl border border-slate-200/80 bg-white shadow-sm">
              <div className="p-6">
                <Outlet />
              </div>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
}
