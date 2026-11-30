import {
  LayoutDashboard, BarChart3, ClipboardCheck, Smartphone, Layers,
  Truck, Users, FileText, PackageCheck, History,
  Wallet, BellRing, ScrollText, ShieldCheck, Settings,
  UserRound, HelpCircle, Coins, Headset, type LucideIcon,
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
        title: 'Platform Command Center', description: 'Real-time view of received devices, verification audits, pickups and lender payouts.',
      },
      {
        to: '/reports', label: 'Reports & Insights', icon: BarChart3, permission: 'dashboard', roles: allAdmins,
        title: 'Reports & Insights', description: 'Intake volume, brand composition, support resolution and lender payout performance.',
      },
    ],
  },
  {
    label: 'Device Intake',
    items: [
      {
        to: '/listings/approvals', label: 'Device Verification', icon: ClipboardCheck, permission: 'audits',
        roles: ['super_admin', 'operations_admin'], badgeKey: 'pending_box_verification', badgeTone: 'amber',
        title: 'Device Verification', description: 'Inspect original-box IMEI evidence before devices go live.',
      },
      {
        to: '/listings', label: 'Device Inventory', icon: Smartphone, permission: 'inventory',
        roles: ['super_admin', 'operations_admin'],
        title: 'Device Inventory', description: 'Submitted smartphone units, IMEI records, verification state and condition.',
      },
      {
        to: '/catalog', label: 'Master Catalog', icon: Layers, permission: 'catalog',
        roles: ['super_admin', 'operations_admin'],
        title: 'Master Device Catalog', description: 'Canonical phone models, variants, images and monthly rent payout quotes.',
      },
    ],
  },
  {
    label: 'Acquisition & Payouts',
    items: [
      {
        to: '/lender-rents', label: 'Phone Lenders (Rent Pe Diye)', icon: Coins, permission: 'contracts',
        roles: allAdmins, badgeKey: 'overdue_lender_rents', badgeTone: 'red',
        title: 'Phone Lenders (Verified & In Admin Custody)',
        description: 'Sirf admin-verified phones jo admin custody me hain — Unique ID, View Details, Legal Contract Proof aur payouts.',
      },
      {
        to: '/returns', label: 'Device Returns', icon: PackageCheck, permission: 'contracts',
        roles: ['super_admin', 'operations_admin'], badgeKey: 'pending_device_returns', badgeTone: 'amber',
        title: 'Device Returns (Return to Original Owner)',
        description: 'Phones near tenure end queued with their original pickup address or user-updated return address from the Android app.',
      },
      {
        to: '/device-history', label: 'Device History', icon: History, permission: 'contracts',
        roles: allAdmins,
        title: 'Rented Device History (All Records)',
        description: 'Complete lifecycle history of every phone given on rent with customer details, payout UTRs, invoices and return tracking.',
      },
      {
        to: '/policies', label: 'Policies & Agreements', icon: FileText, permission: 'contracts',
        roles: ['super_admin', 'operations_admin'],
        title: 'App Legal Policies & 5-Month Agreement',
        description: 'Edit Privacy Policy, Terms & Conditions, and 5-Month Phone Lending Contract shown in the app.',
      },
      {
        to: '/logistics', label: 'Logistics & Tracking', icon: Truck, permission: 'logistics',
        roles: ['super_admin', 'operations_admin'],
        title: 'Logistics & Tracking', description: 'Doorstep device pickups from lenders, return AWBs and live Shiprocket tracking.',
      },
    ],
  },
  {
    label: 'Customers',
    items: [
      {
        to: '/users', label: 'Users', icon: Users, permission: 'users_kyc',
        roles: ['super_admin', 'support_admin', 'operations_admin'],
        title: 'Users', description: 'Registered users directory — Unique ID, Name, Gmail, Phone number and Date joined.',
      },
      {
        to: '/faqs', label: 'FAQ Manager', icon: HelpCircle, permission: 'support',
        roles: allAdmins,
        title: 'FAQ & Knowledge Base Manager', description: 'Create and publish instant answers for device submission, KYC, pickup and payouts.',
      },
      {
        to: '/support', label: 'Support & Complaints', icon: Headset, permission: 'support',
        roles: ['super_admin', 'support_admin', 'operations_admin'], badgeKey: 'open_support_total', badgeTone: 'blue',
        title: 'Support & Complaints', description: 'Handle live AI support conversations, customer complaints, and escalations in one desk.',
      },
    ],
  },
  {
    label: 'Finance',
    items: [
      {
        to: '/finance', label: 'Payouts & Ledger', icon: Wallet, permission: 'finance',
        roles: ['super_admin', 'finance_admin'],
        title: 'Lender Payouts & Disbursement Ledger', description: 'Manage lender payout requests, bank/UPI settlements and monthly disbursement totals.',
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
