import { useCallback, useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Check, X } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatCredits, formatDateTime } from '../../admin/AdminComponents';

export default function AdminWalletAdjustmentsPage() {
  const [data, setData] = useState(null);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const [page, setPage] = useState(0);
  const { register, handleSubmit, reset, formState: { isSubmitting } } = useForm({
    defaultValues: { type: 'CREDIT', amountMinor: 1000 },
  });

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [adj, usr] = await Promise.all([
        adminApi.getWalletAdjustments({ page, size: 20 }),
        adminApi.getUsers({ page: 0, size: 100 }),
      ]);
      setData(adj);
      setUsers(usr.content || []);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load wallet adjustments.');
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    load();
  }, [load]);

  const onSubmit = async (values) => {
    setMsg('');
    setError('');
    try {
      const res = await adminApi.createWalletAdjustment({
        ...values,
        amountMinor: Number(values.amountMinor),
      });
      setMsg(`Adjustment ${res.status === 'PENDING_APPROVAL' ? 'queued for second-level approval' : 'completed atomically'}.`);
      reset({ userId: '', type: 'CREDIT', amountMinor: 1000, reason: '', internalNote: '' });
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create adjustment.');
    }
  };

  const handleApproval = async (id, approve) => {
    await adminApi.approveWalletAdjustment(id, { approve, reason: approve ? 'Approved' : 'Rejected' });
    load();
  };

  return (
    <AdminLayout title="Wallet Adjustments" subtitle="Atomic credit/debit adjustments with large-amount approval workflow">
      {msg && <div className="rounded-lg bg-[#16A34A]/10 border border-[#16A34A]/30 px-4 py-2.5 text-xs font-semibold text-[#16A34A]">{msg}</div>}
      {error && <ErrorState message={error} onRetry={load} />}

      <form onSubmit={handleSubmit(onSubmit)} className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3 items-end">
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Player</label>
          <select {...register('userId', { required: true })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs">
            <option value="">Select user...</option>
            {users.map((u) => (
              <option key={u.userId} value={u.userId}>{u.username} (Bal: {formatCredits(u.walletBalanceMinor)})</option>
            ))}
          </select>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Type</label>
          <select {...register('type', { required: true })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs">
            <option value="CREDIT">CREDIT</option>
            <option value="DEBIT">DEBIT</option>
          </select>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Amount (Minor Units)</label>
          <input type="number" min="1" {...register('amountMinor', { required: true })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Reason (Required)</label>
          <input type="text" {...register('reason', { required: true })} placeholder="Bonus / Correction..." className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <button
          type="submit"
          disabled={isSubmitting}
          className="px-4 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold hover:bg-[#e07316] disabled:opacity-50"
        >
          {isSubmitting ? 'Submitting...' : 'Submit Adjustment'}
        </button>
      </form>

      {loading && <LoadingState />}
      {!loading && data && (
        <DataTable
          columns={[
            { key: 'username', label: 'User' },
            { key: 'type', label: 'Type', render: (a) => <StatusBadge value={a.type} /> },
            { key: 'amountMinor', label: 'Amount', render: (a) => formatCredits(a.amountMinor) },
            { key: 'reason', label: 'Reason' },
            { key: 'requestedByName', label: 'Requested By' },
            { key: 'status', label: 'Status', render: (a) => <StatusBadge value={a.status} /> },
            { key: 'createdAt', label: 'Created', render: (a) => formatDateTime(a.createdAt) },
            {
              key: 'actions',
              label: 'Approval',
              render: (a) =>
                a.status === 'PENDING_APPROVAL' ? (
                  <div className="flex gap-1.5">
                    <button onClick={() => handleApproval(a.id, true)} className="p-1.5 rounded-lg bg-[#16A34A] text-white" title="Approve">
                      <Check className="w-3.5 h-3.5" />
                    </button>
                    <button onClick={() => handleApproval(a.id, false)} className="p-1.5 rounded-lg bg-[#DC2626] text-white" title="Reject">
                      <X className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ) : (
                  <span className="text-xs text-slate-400">{a.approvedByName || '—'}</span>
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
