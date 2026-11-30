import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from '@/contexts/AuthContext';
import { ToastProvider } from '@/components/ui/Toast';
import { Layout } from '@/components/layout/Layout';
import { LoginPage } from '@/pages/LoginPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { ApprovalsPage } from '@/pages/ApprovalsPage';
import { ApprovalDetailPage } from '@/pages/ApprovalDetailPage';
import { ListingsPage } from '@/pages/ListingsPage';
import { CatalogPage } from '@/pages/CatalogPage';
import { LenderRentsPage } from '@/pages/LenderRentsPage';
import { DeviceHistoryPage } from '@/pages/DeviceHistoryPage';
import { DeviceReturnsPage } from '@/pages/DeviceReturnsPage';
import { LegalPoliciesPage } from '@/pages/LegalPoliciesPage';
import { LogisticsPage } from '@/pages/LogisticsPage';
import { FinancePage } from '@/pages/FinancePage';
import { UsersPage } from '@/pages/UsersPage';

import { FaqsPage } from '@/pages/FaqsPage';
import { SettingsPage } from '@/pages/SettingsPage';
import { ProfilePage } from '@/pages/ProfilePage';
import { RolesManagementPage } from '@/pages/RolesManagementPage';
import { ReportsPage } from '@/pages/ReportsPage';
import { NotificationsPage } from '@/pages/NotificationsPage';
import { AuditLogsPage } from '@/pages/AuditLogsPage';
import { SupportCenterPage } from '@/pages/SupportCenterPage';
import { AlertCircle } from 'lucide-react';

function Guard({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) {
    return (
      <div className="min-h-screen bg-slate-50 flex items-center justify-center text-slate-600">
        <div className="flex items-center gap-3 rounded-xl bg-white px-6 py-4 shadow-sm border border-slate-200">
          <div className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse" />
          <span className="text-sm font-medium">Authenticating your session...</span>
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
      <div className="flex min-h-screen items-center justify-center bg-slate-50 p-4">
        <div className="max-w-md w-full space-y-5">
          <div className="text-center">
            <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-rose-100 text-rose-600">
              <AlertCircle className="h-8 w-8" />
            </div>
            <h3 className="text-xl font-bold text-slate-900">Access Restricted</h3>
            <p className="mt-2 text-sm text-slate-500">
              Your administrator account does not have permission to view this module.
            </p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-5">
            <div className="space-y-3 text-sm text-slate-600">
              <p><span className="font-medium text-slate-900">Permission:</span> {permission}</p>
              {roles && (
                <p><span className="font-medium text-slate-900">Required roles:</span> {roles.join(', ')}</p>
              )}
            </div>
          </div>
          <div className="text-center text-xs text-slate-500">
            Please contact a Super Admin to request feature access.
          </div>
        </div>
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
            <Route path="listings/approvals/:id" element={<PermRoute permission="audits" roles={['super_admin', 'operations_admin']}><ApprovalDetailPage /></PermRoute>} />
            <Route path="listings" element={<PermRoute permission="inventory" roles={['super_admin', 'operations_admin']}><ListingsPage /></PermRoute>} />
            <Route path="catalog" element={<PermRoute permission="catalog" roles={['super_admin', 'operations_admin']}><CatalogPage /></PermRoute>} />
            <Route path="banners" element={<Navigate to="/dashboard" replace />} />
            <Route path="pages" element={<Navigate to="/dashboard" replace />} />
            <Route path="contracts" element={<Navigate to="/policies" replace />} />
            <Route path="policies" element={<PermRoute permission="contracts" roles={['super_admin', 'operations_admin']}><LegalPoliciesPage /></PermRoute>} />
            <Route path="lender-rents" element={<PermRoute permission="contracts" roles={['super_admin', 'operations_admin', 'finance_admin', 'support_admin']}><LenderRentsPage /></PermRoute>} />
            <Route path="device-history" element={<PermRoute permission="contracts" roles={['super_admin', 'operations_admin', 'finance_admin', 'support_admin']}><DeviceHistoryPage /></PermRoute>} />
            <Route path="returns" element={<PermRoute permission="contracts" roles={['super_admin', 'operations_admin']}><DeviceReturnsPage /></PermRoute>} />
            <Route path="logistics" element={<PermRoute permission="logistics" roles={['super_admin', 'operations_admin']}><LogisticsPage /></PermRoute>} />
            <Route path="finance" element={<PermRoute permission="finance" roles={['super_admin', 'finance_admin']}><FinancePage /></PermRoute>} />
            <Route path="disputes" element={<Navigate to="/support?tab=complaints" replace />} />
            <Route path="faqs" element={<PermRoute permission="support" roles={['super_admin', 'support_admin', 'operations_admin', 'finance_admin']}><FaqsPage /></PermRoute>} />
            <Route path="complaints" element={<Navigate to="/support?tab=complaints" replace />} />
            <Route path="support" element={<PermRoute permission="support" roles={['super_admin', 'support_admin', 'operations_admin']}><SupportCenterPage /></PermRoute>} />
            <Route path="reviews" element={<Navigate to="/dashboard" replace />} />
            <Route path="growth" element={<Navigate to="/lender-rents" replace />} />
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
