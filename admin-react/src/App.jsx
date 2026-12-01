import { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { useAuthStore } from './store/authStore';
import ProtectedRoute from './components/ProtectedRoute';
import AdminLoginPage from './pages/admin/AdminLoginPage';
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminLiveMonitorPage from './pages/admin/AdminLiveMonitorPage';
import AdminRoundsPage from './pages/admin/AdminRoundsPage';
import AdminRoundDetailPage from './pages/admin/AdminRoundDetailPage';
import AdminBetsPage from './pages/admin/AdminBetsPage';
import AdminBetDetailPage from './pages/admin/AdminBetDetailPage';
import AdminUsersPage from './pages/admin/AdminUsersPage';
import AdminUserDetailPage from './pages/admin/AdminUserDetailPage';
import AdminWalletTransactionsPage from './pages/admin/AdminWalletTransactionsPage';
import AdminWalletAdjustmentsPage from './pages/admin/AdminWalletAdjustmentsPage';
import AdminGameConfigPage from './pages/admin/AdminGameConfigPage';
import AdminRiskPage from './pages/admin/AdminRiskPage';
import AdminReportsPage from './pages/admin/AdminReportsPage';
import AdminStaffPage from './pages/admin/AdminStaffPage';
import AdminAuditLogsPage from './pages/admin/AdminAuditLogsPage';
import AdminSettingsPage from './pages/admin/AdminSettingsPage';
import AdminProfilePage from './pages/admin/AdminProfilePage';

function AdminRoutes() {
  const navigate = useNavigate();
  const logout = useAuthStore((s) => s.logout);

  useEffect(() => {
    const onUnauthorized = () => {
      logout();
      navigate('/admin/login');
    };
    window.addEventListener('il:unauthorized', onUnauthorized);
    return () => window.removeEventListener('il:unauthorized', onUnauthorized);
  }, [logout, navigate]);

  return (
    <Routes>
      <Route path="/" element={<Navigate to="/admin/dashboard" replace />} />
      <Route path="/admin" element={<Navigate to="/admin/dashboard" replace />} />
      <Route path="/admin/login" element={<AdminLoginPage />} />
      <Route path="/admin/dashboard" element={<ProtectedRoute requireAdmin><AdminDashboardPage /></ProtectedRoute>} />
      <Route path="/admin/live-monitor" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST']}><AdminLiveMonitorPage /></ProtectedRoute>} />
      <Route path="/admin/rounds" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST']}><AdminRoundsPage /></ProtectedRoute>} />
      <Route path="/admin/rounds/:roundId" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST']}><AdminRoundDetailPage /></ProtectedRoute>} />
      <Route path="/admin/bets" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST']}><AdminBetsPage /></ProtectedRoute>} />
      <Route path="/admin/bets/:betId" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST']}><AdminBetDetailPage /></ProtectedRoute>} />
      <Route path="/admin/users" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST']}><AdminUsersPage /></ProtectedRoute>} />
      <Route path="/admin/users/:userId" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST']}><AdminUserDetailPage /></ProtectedRoute>} />
      <Route path="/admin/wallet-transactions" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST']}><AdminWalletTransactionsPage /></ProtectedRoute>} />
      <Route path="/admin/wallet-adjustments" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'FINANCE_ADMIN']}><AdminWalletAdjustmentsPage /></ProtectedRoute>} />
      <Route path="/admin/game-config" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'ANALYST']}><AdminGameConfigPage /></ProtectedRoute>} />
      <Route path="/admin/risk" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST']}><AdminRiskPage /></ProtectedRoute>} />
      <Route path="/admin/reports" element={<ProtectedRoute requireAdmin><AdminReportsPage /></ProtectedRoute>} />
      <Route path="/admin/staff" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN']}><AdminStaffPage /></ProtectedRoute>} />
      <Route path="/admin/audit-logs" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'ANALYST']}><AdminAuditLogsPage /></ProtectedRoute>} />
      <Route path="/admin/settings" element={<ProtectedRoute requireAdmin allowedRoles={['SUPER_ADMIN', 'GAME_MANAGER', 'ANALYST']}><AdminSettingsPage /></ProtectedRoute>} />
      <Route path="/admin/profile" element={<ProtectedRoute requireAdmin><AdminProfilePage /></ProtectedRoute>} />
      <Route path="*" element={<Navigate to="/admin/dashboard" replace />} />
    </Routes>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AdminRoutes />
    </BrowserRouter>
  );
}

