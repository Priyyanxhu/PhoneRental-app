import { useState } from 'react';
import { Sidebar } from './Sidebar';
import { TopBar } from './TopBar';
import { Outlet, useLocation } from 'react-router-dom';

const titles: Record<string, string> = {
  '/dashboard': 'Executive Overview',
  '/listings/approvals': 'Listing Approvals & Box Quality Audit',
  '/listings': 'All Listings & Device Inventory',
  '/catalog': 'Master Device Catalog',
  '/banners': 'App Banners & Promotional Campaigns',
  '/pages': 'Dedicated Custom Landing Pages',
  '/contracts': 'Rental Contracts & Lifecycle',
  '/logistics': 'Logistics, Delivery & Tracking Operations',
  '/finance': 'Financial Operations, Escrow & Payouts',
  '/disputes': 'Customer Disputes & Claims Desk',
  '/support': 'Customer Support Desk & Bot Hub',
  '/users': 'User Management & KYC Compliance',
  '/roles': 'Role-Based Access Control & Admin Team',
  '/settings': 'Platform Settings & Operational Rules',
  '/profile': 'Administrator Security & Profile',
};

export function Layout() {
  const { pathname } = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const title = titles[pathname] || 'PhoneRent Admin Portal';

  return (
    <div className="flex min-h-screen bg-slate-50">
      <Sidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
      <div className="flex-1 flex flex-col min-w-0">
        <TopBar title={title} onToggleMenu={() => setMobileMenuOpen(!mobileMenuOpen)} />
        <main className="flex-1 p-4 sm:p-6 overflow-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
