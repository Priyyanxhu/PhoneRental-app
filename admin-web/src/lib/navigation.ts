import {
  LayoutDashboard, BarChart3, ClipboardCheck, Smartphone, Layers, Sparkles,
  BookOpen, FileText, Truck, Users, MessageSquareWarning, Star,
  Wallet, TrendingUp, Scale, BellRing, ScrollText, ShieldCheck, Settings,
  UserRound, HelpCircle, Coins, type LucideIcon,
} from 'lucide-react';

export type NavItem = {
  to: string;
  label: string;
  icon: LucideIcon;
  permission: string;
  roles: string[];
  title: string;
  description: string;
  badgeKey?: string;
  badgeTone?: 'amber' | 'red' | 'emerald' | 'blue' | 'violet';
};

export type NavGroup = {
  label: string;
  items: NavItem[];
};

const allAdmins = ['super_admin', 'operations_admin', 'finance_admin', 'support_admin'];

export const navGroups: NavGroup[] = [
  {
    label: 'Overview',
    items: [
      {
        to: '/dashboard', label: 'Command Center', icon: LayoutDashboard, permission: 'dashboard', roles: allAdmins,
        title: 'Platform Command Center', description: 'Real-time pulse of rentals, escrow, compliance queues and platform health.',
      },
      {
        to: '/reports', label: 'Reports & Insights', icon: BarChart3, permission: 'dashboard', roles: allAdmins,
        title: 'Reports & Business Insights', description: 'Revenue, portfolio composition and operational performance at a glance.',
      },
    ],
  },
  {
    label: 'Marketplace',
    items: [
      {
        to: '/listings/approvals', label: 'Box Quality Audits', icon: ClipboardCheck, permission: 'audits',
        roles: ['super_admin', 'operations_admin'], badgeKey: 'pending_box_verification', badgeTone: 'amber',
        title: 'Box Quality Audits', description: 'Inspect original-box IMEI evidence before devices go live.',
      },
      {
        to: '/listings', label: 'Device Inventory', icon: Smartphone, permission: 'inventory',
        roles: ['super_admin', 'operations_admin'],
        title: 'Device Inventory', description: 'Every listed smartphone, its audit state and live rental linkage.',
      },
      {
        to: '/catalog', label: 'Master Catalog', icon: Layers, permission: 'catalog',
        roles: ['super_admin', 'operations_admin'],
        title: 'Master Device Catalog', description: 'Manage the canonical phone models, variants, pricing and imagery.',
      },
      {
        to: '/banners', label: 'Home Banners', icon: Sparkles, permission: 'banners',
        roles: ['super_admin', 'operations_admin'],
        title: 'Banners & Campaigns', description: 'Curate in-app hero banners, badges and campaign deep links.',
      },
      {
        to: '/pages', label: 'Dedicated Pages', icon: BookOpen, permission: 'pages',
        roles: ['super_admin', 'operations_admin'],
        title: 'Dedicated Landing Pages', description: 'Publish story-driven content pages that open inside the app.',
      },
    ],
  },
  {
    label: 'Rentals',
    items: [
      {
        to: '/contracts', label: 'Rental Contracts', icon: FileText, permission: 'contracts',
        roles: ['super_admin', 'operations_admin', 'finance_admin'], badgeKey: 'active_contracts', badgeTone: 'emerald',
        title: 'Rental Contracts & Lifecycle', description: 'Handovers, OTP checkouts, returns, extensions and inspections.',
      },
      {
        to: '/lender-rents', label: 'Lender Rent Dues', icon: Coins, permission: 'contracts',
        roles: allAdmins, badgeKey: 'overdue_lender_rents', badgeTone: 'red',
        title: 'Lender Rent Dues & 5-Month Payouts', description: 'Track users who lent phones, monthly rental schedules, and record UPI payouts.',
      },
      {
        to: '/logistics', label: 'Logistics & Tracking', icon: Truck, permission: 'logistics',
        roles: ['super_admin', 'operations_admin'],
        title: 'Logistics & Tracking', description: 'Shiprocket shipments, AWB assignment, pickups, labels and live tracking.',
      },
    ],
  },
  {
    label: 'Customers',
    items: [
      {
        to: '/users', label: 'Users & KYC', icon: Users, permission: 'users_kyc',
        roles: ['super_admin', 'support_admin', 'operations_admin'], badgeKey: 'pending_kyc', badgeTone: 'amber',
        title: 'Users & KYC Compliance', description: 'Identity verification, account health, bans and payout details.',
      },
      {
        to: '/faqs', label: 'FAQ Manager', icon: HelpCircle, permission: 'support',
        roles: allAdmins,
        title: 'FAQ & Knowledge Base Manager', description: 'Create and publish instant answers for renting, KYC, delivery and payouts.',
      },
      {
        to: '/complaints', label: 'Complaints Desk', icon: MessageSquareWarning, permission: 'support',
        roles: ['super_admin', 'support_admin', 'operations_admin'], badgeKey: 'open_complaints', badgeTone: 'red',
        title: 'Complaints & Grievances', description: 'Investigate, respond to and close customer grievances with a full audit trail.',
      },
      {
        to: '/reviews', label: 'Reviews & Ratings', icon: Star, permission: 'support',
        roles: ['super_admin', 'support_admin', 'operations_admin'],
        title: 'Reviews & Ratings', description: 'Monitor two-sided rental feedback and remove abusive content.',
      },
    ],
  },
  {
    label: 'Finance',
    items: [
      {
        to: '/finance', label: 'Finance & Payouts', icon: Wallet, permission: 'finance',
        roles: ['super_admin', 'finance_admin'],
        title: 'Finance, Escrow & Payouts', description: 'Collections, payout approvals, escrow balances and revenue analytics.',
      },
      {
        to: '/growth', label: 'Growth & Protection', icon: TrendingUp, permission: 'finance',
        roles: ['super_admin', 'finance_admin', 'operations_admin'], badgeKey: 'pending_referrals', badgeTone: 'violet',
        title: 'Growth, Referrals & Protection', description: 'Referral rewards and device protection policies across active rentals.',
      },
      {
        to: '/disputes', label: 'Disputes & Claims', icon: Scale, permission: 'disputes',
        roles: ['super_admin', 'support_admin'], badgeKey: 'open_disputes', badgeTone: 'red',
        title: 'Disputes & Claims Desk', description: 'Arbitrate damage, delivery and deposit claims with evidence review.',
      },
    ],
  },
  {
    label: 'System',
    items: [
      {
        to: '/notifications', label: 'Notification Center', icon: BellRing, permission: 'support',
        roles: ['super_admin', 'operations_admin', 'support_admin'],
        title: 'Notification Center', description: 'Broadcast announcements and audit the notification delivery log.',
      },
      {
        to: '/audit-logs', label: 'Audit Trail', icon: ScrollText, permission: 'settings_rbac',
        roles: ['super_admin'],
        title: 'Administrative Audit Trail', description: 'Immutable history of sensitive admin and financial actions.',
      },
      {
        to: '/roles', label: 'Admin Roles', icon: ShieldCheck, permission: 'roles_management',
        roles: ['super_admin'],
        title: 'Admin Roles & Access', description: 'Grant granular permissions to the internal operations team.',
      },
      {
        to: '/settings', label: 'Platform Rules', icon: Settings, permission: 'settings_rbac',
        roles: ['super_admin'],
        title: 'Platform Settings', description: 'Commercial rules, rent matrix, inspection hub and seed controls.',
      },
      {
        to: '/profile', label: 'My Security', icon: UserRound, permission: 'profile', roles: allAdmins,
        title: 'Administrator Security', description: 'Password rotation, payout account and session hygiene.',
      },
    ],
  },
];

export const navItems = navGroups.flatMap((group) => group.items);

export function findNavItem(pathname: string): NavItem | undefined {
  return navItems.find((item) => item.to === pathname) ||
    navItems.find((item) => item.to !== '/dashboard' && pathname.startsWith(item.to));
}
