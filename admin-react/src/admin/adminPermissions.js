export const ADMIN_ROLES = [
  'ADMIN',
  'SUPER_ADMIN',
  'GAME_MANAGER',
  'FINANCE_ADMIN',
  'SUPPORT_ADMIN',
  'ANALYST',
  'VIEWER',
];

export function normalizeAdminRole(role) {
  if (!role) return null;
  if (role === 'ADMIN') return 'SUPER_ADMIN';
  return ADMIN_ROLES.includes(role) ? role : null;
}

export function isAdminRole(role) {
  return Boolean(normalizeAdminRole(role));
}

export const ADMIN_MENU_ITEMS = [
  { key: 'dashboard', label: 'Dashboard', path: '/admin/dashboard', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST', 'VIEWER'] },
  { key: 'live-monitor', label: 'Live Game Monitor', path: '/admin/live-monitor', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST'] },
  { key: 'rounds', label: 'Round Management', path: '/admin/rounds', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST'] },
  { key: 'bets', label: 'Bet Management', path: '/admin/bets', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST'] },
  { key: 'users', label: 'User Management', path: '/admin/users', roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST'] },
  { key: 'wallet', label: 'Wallet & Transactions', path: '/admin/wallet-transactions', roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST'] },
  { key: 'game-config', label: 'Game Configuration', path: '/admin/game-config', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'ANALYST'] },
  { key: 'risk', label: 'Risk & Limits', path: '/admin/risk', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'SUPPORT_ADMIN', 'ANALYST'] },
  { key: 'reports', label: 'Reports & Analytics', path: '/admin/reports', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST', 'VIEWER'] },
  { key: 'staff', label: 'Admin Staff', path: '/admin/staff', roles: ['SUPER_ADMIN'] },
  { key: 'audit-logs', label: 'Audit Logs', path: '/admin/audit-logs', roles: ['SUPER_ADMIN', 'ANALYST'] },
  { key: 'settings', label: 'System Settings', path: '/admin/settings', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'ANALYST'] },
  { key: 'profile', label: 'My Profile', path: '/admin/profile', roles: ['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST', 'VIEWER'] },
];

export function canAccessMenuItem(role, item) {
  const norm = normalizeAdminRole(role);
  if (!norm) return false;
  return item.roles.includes(norm);
}
