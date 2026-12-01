import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity,
  BarChart3,
  Coins,
  FileText,
  LayoutDashboard,
  LogOut,
  Menu,
  Radio,
  Settings,
  ShieldAlert,
  Sliders,
  Ticket,
  Timer,
  UserCheck,
  UserCog,
  Users,
  X,
} from 'lucide-react';
import { useAuthStore } from '../store/authStore';
import { ADMIN_MENU_ITEMS, canAccessMenuItem, normalizeAdminRole } from './adminPermissions';

const ICONS = {
  dashboard: LayoutDashboard,
  'live-monitor': Radio,
  rounds: Timer,
  bets: Ticket,
  users: Users,
  wallet: Coins,
  'game-config': Sliders,
  risk: ShieldAlert,
  reports: BarChart3,
  staff: UserCog,
  'audit-logs': FileText,
  settings: Settings,
  profile: UserCheck,
};

export default function AdminLayout({ title, subtitle, actions, children }) {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);

  const role = normalizeAdminRole(user?.role);
  const visibleMenu = ADMIN_MENU_ITEMS.filter((item) => canAccessMenuItem(user?.role, item));

  const handleLogout = () => {
    logout();
    navigate('/admin/login');
  };

  return (
    <div className="min-h-screen bg-[#F7F8FC] flex">
      {sidebarOpen && (
        <div
          className="fixed inset-0 bg-black/40 z-30 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <aside
        className={`fixed lg:static inset-y-0 left-0 z-40 w-64 bg-[#161B4D] text-white flex flex-col transition-transform duration-200 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="px-5 py-4 border-b border-white/10 flex items-center justify-between">
          <Link to="/admin/dashboard" className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-[#F58220] flex items-center justify-center font-black text-white shadow">
              IL
            </div>
            <div>
              <p className="text-sm font-bold leading-tight text-white">Instant Lottery</p>
              <p className="text-[11px] text-[#FFB000] font-semibold">ADMIN CONSOLE</p>
            </div>
          </Link>
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden text-white/70 hover:text-white">
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {visibleMenu.map((item) => {
            const Icon = ICONS[item.key] || Activity;
            const active = location.pathname === item.path || location.pathname.startsWith(item.path + '/');
            return (
              <Link
                key={item.key}
                to={item.path}
                onClick={() => setSidebarOpen(false)}
                className={`flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                  active
                    ? 'bg-[#F58220] text-white shadow-sm'
                    : 'text-slate-300 hover:bg-white/10 hover:text-white'
                }`}
              >
                <Icon className="w-4 h-4 shrink-0" />
                <span className="truncate">{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="p-3 border-t border-white/10">
          <button
            onClick={handleLogout}
            className="w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium text-red-300 hover:bg-red-500/15 hover:text-red-200 transition-colors"
          >
            <LogOut className="w-4 h-4" />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      <div className="flex-1 min-w-0 flex flex-col">
        <header className="bg-white border-b border-slate-200 px-4 lg:px-6 py-3.5 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100"
              aria-label="Open menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="min-w-0">
              <h1 className="text-lg font-bold text-[#161B4D] truncate">{title}</h1>
              {subtitle && <p className="text-xs text-slate-500 truncate">{subtitle}</p>}
            </div>
          </div>

          <div className="flex items-center gap-3 shrink-0">
            {actions}
            <div className="hidden sm:flex items-center gap-2 pl-3 border-l border-slate-200">
              <div className="text-right">
                <p className="text-xs font-bold text-[#161B4D]">{user?.username || 'Admin'}</p>
                <p className="text-[11px] font-semibold text-[#F58220]">{role}</p>
              </div>
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-6 space-y-6">{children}</main>
      </div>
    </div>
  );
}
