import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { ShieldAlert } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatDateTime } from '../../admin/AdminComponents';

export default function AdminRiskPage() {
  const [data, setData] = useState(null);
  const [users, setUsers] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const { register, handleSubmit, reset } = useForm({ defaultValues: { severity: 'HIGH', indicatorType: 'HIGH_BET_AMOUNT' } });

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page, size: 20 };
      if (statusFilter) params.status = statusFilter;
      const [flags, usr] = await Promise.all([adminApi.getRiskFlags(params), adminApi.getUsers({ page: 0, size: 100 })]);
      setData(flags);
      setUsers(usr.content || []);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load risk flags.');
    } finally {
      setLoading(false);
    }
  }, [page, statusFilter]);

  useEffect(() => {
    load();
  }, [load]);

  const onCreate = async (values) => {
    await adminApi.createRiskFlag(values);
    reset({ userId: '', indicatorType: 'HIGH_BET_AMOUNT', severity: 'HIGH', description: '' });
    load();
  };

  const handleResolve = async (id, status) => {
    await adminApi.updateRiskFlag(id, { status, internalNote: `Marked ${status}` });
    load();
  };

  return (
    <AdminLayout title="Risk & Limits" subtitle="Suspicious activity flags, multi-account/IP indicators & review queue">
      <form onSubmit={handleSubmit(onCreate)} className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3 items-end">
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">User</label>
          <select {...register('userId', { required: true })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs">
            <option value="">Select user...</option>
            {users.map((u) => <option key={u.userId} value={u.userId}>{u.username}</option>)}
          </select>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Indicator</label>
          <select {...register('indicatorType')} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs">
            <option value="HIGH_BET_AMOUNT">Very High Bet Amount</option>
            <option value="MULTI_ACCOUNT_IP">Multiple Accounts Same IP</option>
            <option value="MULTI_ACCOUNT_DEVICE">Multiple Accounts Same Device</option>
            <option value="RAPID_BETTING">Frequent Rapid Betting</option>
            <option value="LARGE_ADJUSTMENT">Large Wallet Adjustment</option>
            <option value="UNUSUAL_PATTERN">Unusual Betting Pattern</option>
          </select>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Severity</label>
          <select {...register('severity')} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs">
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
            <option value="CRITICAL">CRITICAL</option>
          </select>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Description</label>
          <input type="text" {...register('description', { required: true })} placeholder="Details..." className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <button className="inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg bg-[#DC2626] text-white text-xs font-semibold">
          <ShieldAlert className="w-3.5 h-3.5" /> Flag User
        </button>
      </form>

      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 flex items-center gap-3">
        <select value={statusFilter} onChange={(e) => { setPage(0); setStatusFilter(e.target.value); }} className="rounded-lg border border-slate-300 px-3 py-2 text-xs">
          <option value="">All Flag Statuses</option>
          <option value="OPEN">OPEN</option>
          <option value="UNDER_REVIEW">UNDER_REVIEW</option>
          <option value="RESOLVED">RESOLVED</option>
          <option value="DISMISSED">DISMISSED</option>
        </select>
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && (
        <DataTable
          columns={[
            { key: 'username', label: 'User', render: (f) => <Link to={`/admin/users/${f.userId}`} className="text-[#F58220] font-semibold hover:underline">{f.username || f.userId}</Link> },
            { key: 'indicatorType', label: 'Indicator' },
            { key: 'severity', label: 'Severity', render: (f) => <StatusBadge value={f.severity} /> },
            { key: 'description', label: 'Description' },
            { key: 'status', label: 'Status', render: (f) => <StatusBadge value={f.status} /> },
            { key: 'createdAt', label: 'Created', render: (f) => formatDateTime(f.createdAt) },
            {
              key: 'actions',
              label: 'Actions',
              render: (f) => (
                <div className="flex gap-1.5">
                  <button onClick={() => handleResolve(f.id, 'RESOLVED')} className="px-2 py-1 rounded bg-[#16A34A] text-white text-xs font-semibold">Resolve</button>
                  <button onClick={() => handleResolve(f.id, 'DISMISSED')} className="px-2 py-1 rounded border border-slate-200 text-xs font-semibold">Dismiss</button>
                </div>
              ),
            },
          ]}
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
