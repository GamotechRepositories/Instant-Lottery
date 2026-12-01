import { Navigate, useLocation } from 'react-router-dom';
import { useAuthStore } from '../store/authStore';
import { isAdminRole, normalizeAdminRole } from '../admin/adminPermissions';

export default function ProtectedRoute({ children, requireAdmin = false, allowedRoles = null }) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const user = useAuthStore((s) => s.user);
  const location = useLocation();

  if (!isAuthenticated) {
    const loginPath = requireAdmin || location.pathname.startsWith('/admin') ? '/admin/login' : '/login';
    return <Navigate to={loginPath} replace />;
  }

  if (requireAdmin && !isAdminRole(user?.role)) {
    return <Navigate to="/" replace />;
  }

  if (allowedRoles && allowedRoles.length > 0) {
    const norm = normalizeAdminRole(user?.role);
    if (!norm || !allowedRoles.includes(norm)) {
      return <Navigate to="/admin/dashboard" replace />;
    }
  }

  return children;
}
