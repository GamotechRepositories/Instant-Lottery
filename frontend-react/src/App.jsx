import { useEffect } from 'react';
import { BrowserRouter, Route, Routes, useNavigate } from 'react-router-dom';
import { useAuthStore } from './store/authStore';
import ToastContainer from './components/ToastContainer';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import InstantLotteryPage from './pages/InstantLotteryPage';
import MyHistoryPage from './pages/MyHistoryPage';
import WalletPage from './pages/WalletPage';
import AdminDashboardPage from './pages/AdminDashboardPage';
import NotFoundPage from './pages/NotFoundPage';

function AppRoutes() {
  const navigate = useNavigate();
  const logout = useAuthStore((s) => s.logout);
  const setAuth = useAuthStore((s) => s.setAuth);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const token = params.get('token');
    const partnerCode = params.get('partner_code');
    if (token && partnerCode) {
      const sessionMeta = {
        token,
        partnerCode,
        gid: params.get('gid') || '',
        gameCode: params.get('game_code') || '',
        username: params.get('username') || '',
        userId: params.get('user_id') || '',
        currency: params.get('currency') || 'INR',
        lang: params.get('lang') || 'en',
        extsess: params.get('extsess') || '',
        closeUrl: params.get('close_url') || '',
      };
      sessionStorage.setItem('il_launch_session', JSON.stringify(sessionMeta));

      import('./api/client').then(({ default: apiClient }) => {
        apiClient
          .post('/auth/launch-session', sessionMeta)
          .then((res) => {
            setAuth(res.data);
          })
          .catch(() => {});
      });
    }
  }, [setAuth]);

  useEffect(() => {
    const onUnauthorized = () => {
      logout();
      navigate('/login');
    };
    window.addEventListener('il:unauthorized', onUnauthorized);
    return () => window.removeEventListener('il:unauthorized', onUnauthorized);
  }, [logout, navigate]);

  return (
    <>
      <ToastContainer />
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/" element={<InstantLotteryPage />} />
        <Route
          path="/history"
          element={
            <ProtectedRoute>
              <MyHistoryPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/wallet"
          element={
            <ProtectedRoute>
              <WalletPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin"
          element={
            <ProtectedRoute requireAdmin>
              <AdminDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}
