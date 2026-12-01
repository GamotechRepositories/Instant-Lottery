import apiClient from '../api/client';

export const adminApi = {
  // Dashboard
  getDashboard: (params) => apiClient.get('/admin/dashboard', { params }).then((r) => r.data),
  getDashboardCharts: (params) => apiClient.get('/admin/dashboard/charts', { params }).then((r) => r.data),

  // Live Monitor
  getLiveRounds: () => apiClient.get('/admin/live-rounds').then((r) => r.data),
  getLiveRound: (mode) => apiClient.get(`/admin/live-rounds/${mode}`).then((r) => r.data),

  // Rounds
  getRounds: (params) => apiClient.get('/admin/rounds', { params }).then((r) => r.data),
  getRoundDetail: (roundId) => apiClient.get(`/admin/rounds/${roundId}`).then((r) => r.data),
  getRoundBets: (roundId, params) => apiClient.get(`/admin/rounds/${roundId}/bets`, { params }).then((r) => r.data),
  markRoundForReview: (roundId, reason) => apiClient.post(`/admin/rounds/${roundId}/review`, { reason }).then((r) => r.data),
  exportRoundCsv: (roundId) =>
    apiClient.get(`/admin/rounds/${roundId}/export`, { responseType: 'blob' }).then((r) => r.data),

  // Bets
  getBets: (params) => apiClient.get('/admin/bets', { params }).then((r) => r.data),
  getBetDetail: (betId) => apiClient.get(`/admin/bets/${betId}`).then((r) => r.data),
  flagBet: (betId, payload) => apiClient.post(`/admin/bets/${betId}/flag`, payload).then((r) => r.data),

  // Users
  getUsers: (params) => apiClient.get('/admin/users', { params }).then((r) => r.data),
  getUserDetail: (userId) => apiClient.get(`/admin/users/${userId}`).then((r) => r.data),
  updateUserStatus: (userId, payload) => apiClient.patch(`/admin/users/${userId}/status`, payload).then((r) => r.data),
  updateUserLimits: (userId, payload) => apiClient.patch(`/admin/users/${userId}/limits`, payload).then((r) => r.data),
  addUserNote: (userId, payload) => apiClient.post(`/admin/users/${userId}/notes`, payload).then((r) => r.data),

  // Wallet & Adjustments
  getTransactions: (params) => apiClient.get('/admin/transactions', { params }).then((r) => r.data),
  getUserWallet: (userId) => apiClient.get(`/admin/wallets/${userId}`).then((r) => r.data),
  getWalletAdjustments: (params) => apiClient.get('/admin/wallet-adjustments', { params }).then((r) => r.data),
  createWalletAdjustment: (payload) => apiClient.post('/admin/wallet-adjustments', payload).then((r) => r.data),
  approveWalletAdjustment: (adjustmentId, payload) =>
    apiClient.post(`/admin/wallet-adjustments/${adjustmentId}/approve`, payload).then((r) => r.data),

  // Game Config & Maintenance
  getFullGameConfig: () => apiClient.get('/admin/game-config').then((r) => r.data),
  createConfigVersion: (payload) => apiClient.post('/admin/game-config/version', payload).then((r) => r.data),
  updateGameMode: (modeCode, payload) => apiClient.put(`/admin/game-modes/${modeCode}`, payload).then((r) => r.data),
  updateMaintenanceMode: (payload) => apiClient.patch('/admin/maintenance-mode', payload).then((r) => r.data),

  // Risk
  getRiskFlags: (params) => apiClient.get('/admin/risk/flags', { params }).then((r) => r.data),
  createRiskFlag: (payload) => apiClient.post('/admin/risk/flags', payload).then((r) => r.data),
  updateRiskFlag: (flagId, payload) => apiClient.patch(`/admin/risk/flags/${flagId}`, payload).then((r) => r.data),

  // Reports
  getDailyReport: (params) => apiClient.get('/admin/reports/daily', { params }).then((r) => r.data),
  getGameModesReport: (params) => apiClient.get('/admin/reports/game-modes', { params }).then((r) => r.data),
  getUsersReport: (params) => apiClient.get('/admin/reports/users', { params }).then((r) => r.data),
  getWalletReport: (params) => apiClient.get('/admin/reports/wallet', { params }).then((r) => r.data),
  exportReportCsv: (params) =>
    apiClient.get('/admin/reports/export', { params, responseType: 'blob' }).then((r) => r.data),

  // Staff
  getStaff: (params) => apiClient.get('/admin/staff', { params }).then((r) => r.data),
  createStaff: (payload) => apiClient.post('/admin/staff', payload).then((r) => r.data),
  updateStaffRole: (adminId, payload) => apiClient.patch(`/admin/staff/${adminId}`, payload).then((r) => r.data),
  updateStaffStatus: (adminId, payload) => apiClient.patch(`/admin/staff/${adminId}/status`, payload).then((r) => r.data),

  // Audit Logs
  getAuditLogs: (params) => apiClient.get('/admin/audit-logs', { params }).then((r) => r.data),

  // Settings & Profile
  getSettings: () => apiClient.get('/admin/settings').then((r) => r.data),
  updateSettings: (payload) => apiClient.put('/admin/settings', payload).then((r) => r.data),
  getProfile: () => apiClient.get('/admin/profile').then((r) => r.data),
  changePassword: (payload) => apiClient.patch('/admin/profile/password', payload).then((r) => r.data),
  toggle2FA: (enabled) => apiClient.patch('/admin/profile/2fa', { enabled }).then((r) => r.data),
};

export function triggerBlobDownload(blob, filename) {
  const url = window.URL.createObjectURL(new Blob([blob]));
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(url);
}
