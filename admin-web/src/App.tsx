import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from '@/contexts/AuthContext';
import { Layout } from '@/components/layout/Layout';
import { LoginPage } from '@/pages/LoginPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { ApprovalsPage } from '@/pages/ApprovalsPage';
import { ListingsPage } from '@/pages/ListingsPage';
import { CatalogPage } from '@/pages/CatalogPage';
import { ContractsPage } from '@/pages/ContractsPage';
import { LogisticsPage } from '@/pages/LogisticsPage';
import { FinancePage } from '@/pages/FinancePage';
import { DisputesPage } from '@/pages/DisputesPage';
import { UsersPage } from '@/pages/UsersPage';
import { SupportPage } from '@/pages/SupportPage';
import { SettingsPage } from '@/pages/SettingsPage';
import { ProfilePage } from '@/pages/ProfilePage';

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
      <BrowserRouter basename={basename}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<Guard><Layout /></Guard>}>
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="listings/approvals" element={<ApprovalsPage />} />
            <Route path="listings" element={<ListingsPage />} />
            <Route path="catalog" element={<CatalogPage />} />
            <Route path="contracts" element={<ContractsPage />} />
            <Route path="logistics" element={<LogisticsPage />} />
            <Route path="finance" element={<FinancePage />} />
            <Route path="disputes" element={<DisputesPage />} />
            <Route path="support" element={<SupportPage />} />
            <Route path="users" element={<UsersPage />} />
            <Route path="settings" element={<SettingsPage />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
