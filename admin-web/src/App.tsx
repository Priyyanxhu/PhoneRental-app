import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from '@/contexts/AuthContext';
import { ToastProvider } from '@/components/ui/Toast';
import { Layout } from '@/components/layout/Layout';
import { LoginPage } from '@/pages/LoginPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { ApprovalsPage } from '@/pages/ApprovalsPage';
import { ListingsPage } from '@/pages/ListingsPage';
import { CatalogPage } from '@/pages/CatalogPage';
import { ContractsPage } from '@/pages/ContractsPage';
import { LenderRentsPage } from '@/pages/LenderRentsPage';
import { LogisticsPage } from '@/pages/LogisticsPage';
import { FinancePage } from '@/pages/FinancePage';
import { DisputesPage } from '@/pages/DisputesPage';
import { UsersPage } from '@/pages/UsersPage';

import { FaqsPage } from '@/pages/FaqsPage';
import { SettingsPage } from '@/pages/SettingsPage';
import { ProfilePage } from '@/pages/ProfilePage';
import { BannersPage } from '@/pages/BannersPage';
import { CustomPagesPage } from '@/pages/CustomPagesPage';
import { RolesManagementPage } from '@/pages/RolesManagementPage';
import { ReportsPage } from '@/pages/ReportsPage';
import { ComplaintsPage } from '@/pages/ComplaintsPage';
import { ReviewsPage } from '@/pages/ReviewsPage';
import { GrowthPage } from '@/pages/GrowthPage';
import { NotificationsPage } from '@/pages/NotificationsPage';
import { AuditLogsPage } from '@/pages/AuditLogsPage';

function Guard({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) {
    return (
      <div className="min-h-screen bg-slate-900 flex items-center justify-center text-slate-300 text-sm">
        <div className="flex items-center gap-3">
          <span className="w-3 h-3 rounded-full bg-emerald-400 animate-ping" />
          <span>Loading PhoneRent Admin Session...</span>
        </div>
      </div>
    );
  }
  if (!user) return <Navigate to="/login" replace />;
  if (!user.is_admin) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

function PermRoute({
  permission,
  roles,
  children,
}: {
  permission: string;
  roles?: string[];
  children: React.ReactNode;
}) {
  const { canAccess } = useAuth();
  if (!canAccess(permission, roles)) {
    return (
      <div className="max-w-md mx-auto my-16 p-6 bg-white border border-slate-200 rounded-2xl shadow-sm text-center space-y-3">
        <div className="w-12 h-12 rounded-full bg-amber-50 text-amber-600 flex items-center justify-center mx-auto text-xl font-bold">
          !
        </div>
        <h3 className="font-bold text-slate-900 text-sm">Access Restricted by RBAC Policy</h3>
        <p className="text-xs text-slate-500 leading-relaxed">
          Your administrator account does not have permission to view or manage this feature module. Please contact Super Admin to request feature access.
        </p>
      </div>
    );
  }
  return <>{children}</>;
}

const getBasename = () => {
  if (typeof window !== 'undefined' && window.location.pathname.startsWith('/admin')) {
    return '/admin';
  }
  return (import.meta.env.VITE_ROUTER_BASENAME as string | undefined) || '/';
};

export default function App() {
  const basename = getBasename();
  return (
    <AuthProvider>
      <ToastProvider>
      <BrowserRouter basename={basename}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<Guard><Layout /></Guard>}>
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="dashboard" element={<PermRoute permission="dashboard" roles={['super_admin', 'operations_admin', 'finance_admin', 'support_admin']}><DashboardPage /></PermRoute>} />
            <Route path="reports" element={<PermRoute permission="dashboard" roles={['super_admin', 'operations_admin', 'finance_admin', 'support_admin']}><ReportsPage /></PermRoute>} />
            <Route path="listings/approvals" element={<PermRoute permission="audits" roles={['super_admin', 'operations_admin']}><ApprovalsPage /></PermRoute>} />
            <Route path="listings" element={<PermRoute permission="inventory" roles={['super_admin', 'operations_admin']}><ListingsPage /></PermRoute>} />
            <Route path="catalog" element={<PermRoute permission="catalog" roles={['super_admin', 'operations_admin']}><CatalogPage /></PermRoute>} />
            <Route path="banners" element={<PermRoute permission="banners" roles={['super_admin', 'operations_admin']}><BannersPage /></PermRoute>} />
            <Route path="pages" element={<PermRoute permission="pages" roles={['super_admin', 'operations_admin']}><CustomPagesPage /></PermRoute>} />
            <Route path="contracts" element={<PermRoute permission="contracts" roles={['super_admin', 'operations_admin', 'finance_admin']}><ContractsPage /></PermRoute>} />
            <Route path="lender-rents" element={<PermRoute permission="contracts" roles={['super_admin', 'operations_admin', 'finance_admin', 'support_admin']}><LenderRentsPage /></PermRoute>} />
            <Route path="logistics" element={<PermRoute permission="logistics" roles={['super_admin', 'operations_admin']}><LogisticsPage /></PermRoute>} />
            <Route path="finance" element={<PermRoute permission="finance" roles={['super_admin', 'finance_admin']}><FinancePage /></PermRoute>} />
            <Route path="disputes" element={<PermRoute permission="disputes" roles={['super_admin', 'support_admin']}><DisputesPage /></PermRoute>} />
            <Route path="faqs" element={<PermRoute permission="support" roles={['super_admin', 'support_admin', 'operations_admin', 'finance_admin']}><FaqsPage /></PermRoute>} />
            <Route path="complaints" element={<PermRoute permission="support" roles={['super_admin', 'support_admin', 'operations_admin']}><ComplaintsPage /></PermRoute>} />
            <Route path="reviews" element={<PermRoute permission="support" roles={['super_admin', 'support_admin', 'operations_admin']}><ReviewsPage /></PermRoute>} />
            <Route path="growth" element={<PermRoute permission="finance" roles={['super_admin', 'finance_admin', 'operations_admin']}><GrowthPage /></PermRoute>} />
            <Route path="notifications" element={<PermRoute permission="support" roles={['super_admin', 'operations_admin', 'support_admin']}><NotificationsPage /></PermRoute>} />
            <Route path="audit-logs" element={<PermRoute permission="settings_rbac" roles={['super_admin']}><AuditLogsPage /></PermRoute>} />
            <Route path="users" element={<PermRoute permission="users_kyc" roles={['super_admin', 'support_admin', 'operations_admin']}><UsersPage /></PermRoute>} />
            <Route path="roles" element={<PermRoute permission="roles_management" roles={['super_admin']}><RolesManagementPage /></PermRoute>} />
            <Route path="settings" element={<PermRoute permission="settings_rbac" roles={['super_admin']}><SettingsPage /></PermRoute>} />
            <Route path="profile" element={<ProfilePage />} />
            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Route>
          <Route path="*" element={<Navigate to="/login" replace />} />
        </Routes>
      </BrowserRouter>
      </ToastProvider>
    </AuthProvider>
  );
}
