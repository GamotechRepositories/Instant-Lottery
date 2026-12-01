import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, Search } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatCredits, formatDateTime } from '../../admin/AdminComponents';

export default function AdminUsersPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [riskLevel, setRiskLevel] = useState('');

  const loadUsers = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page, size: 20 };
      if (search) params.search = search;
      if (status) params.status = status;
      if (riskLevel) params.riskLevel = riskLevel;
      const res = await adminApi.getUsers(params);
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load users.');
    } finally {
      setLoading(false);
    }
  }, [page, search, status, riskLevel]);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const columns = [
    { key: 'userId', label: 'User ID', render: (u) => <span className="font-mono text-xs">{u.userId.slice(0, 8)}...</span> },
    { key: 'username', label: 'Username', render: (u) => <span className="font-semibold text-[#161B4D]">{u.username}</span> },
    { key: 'email', label: 'Email' },
    { key: 'mobileNumber', label: 'Mobile', render: (u) => u.mobileNumber || '—' },
    { key: 'createdAt', label: 'Registered', render: (u) => formatDateTime(u.createdAt) },
    { key: 'walletBalanceMinor', label: 'Balance', render: (u) => formatCredits(u.walletBalanceMinor) },
    { key: 'totalBetAmountMinor', label: 'Total Bet', render: (u) => formatCredits(u.totalBetAmountMinor) },
    { key: 'totalPayoutMinor', label: 'Total Payout', render: (u) => formatCredits(u.totalPayoutMinor) },
    {
      key: 'netProfitLossMinor',
      label: 'Net P/L',
      render: (u) => (
        <span className={u.netProfitLossMinor >= 0 ? 'text-[#16A34A] font-semibold' : 'text-[#DC2626] font-semibold'}>
          {formatCredits(u.netProfitLossMinor)}
        </span>
      ),
    },
    { key: 'lastLoginAt', label: 'Last Login', render: (u) => formatDateTime(u.lastLoginAt) },
    { key: 'status', label: 'Status', render: (u) => <StatusBadge value={u.status} /> },
    { key: 'riskLevel', label: 'Risk', render: (u) => <StatusBadge value={u.riskLevel} /> },
    {
      key: 'action',
      label: 'Action',
      render: (u) => (
        <Link
          to={`/admin/users/${u.userId}`}
          className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-[#161B4D] text-white text-xs font-semibold hover:bg-[#232a6e]"
        >
          <Eye className="w-3.5 h-3.5" /> Profile
        </Link>
      ),
    },
  ];

  return (
    <AdminLayout title="User Management" subtitle="Player accounts, balances, risk levels & status controls">
      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-3 gap-3">
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            type="text"
            placeholder="Search username, email, mobile or ID..."
            value={search}
            onChange={(e) => { setPage(0); setSearch(e.target.value); }}
            className="w-full pl-9 pr-3 py-2 rounded-lg border border-slate-300 text-xs"
          />
        </div>
        <select
          value={status}
          onChange={(e) => { setPage(0); setStatus(e.target.value); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="">All Statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="SUSPENDED">SUSPENDED</option>
          <option value="BLOCKED">BLOCKED</option>
          <option value="SELF_EXCLUDED">SELF_EXCLUDED</option>
          <option value="UNDER_REVIEW">UNDER_REVIEW</option>
        </select>
        <select
          value={riskLevel}
          onChange={(e) => { setPage(0); setRiskLevel(e.target.value); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="">All Risk Levels</option>
          <option value="LOW">LOW</option>
          <option value="MEDIUM">MEDIUM</option>
          <option value="HIGH">HIGH</option>
          <option value="CRITICAL">CRITICAL</option>
        </select>
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={loadUsers} />}
      {!loading && !error && data && (
        <DataTable
          columns={columns}
          rows={data.content || []}
          page={data.page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}
    </AdminLayout>
  );
}
