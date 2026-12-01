import { useState } from 'react';
import { AlertCircle, ChevronLeft, ChevronRight, Inbox, Loader2, X } from 'lucide-react';

export function formatCredits(minor) {
  const num = Number(minor || 0);
  return num.toLocaleString('en-IN');
}

export function formatDateTime(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleString();
}

export function StatCard({ title, value, subtitle, icon: Icon, accent = 'orange' }) {
  const accentMap = {
    orange: 'bg-[#F58220]/10 text-[#F58220]',
    gold: 'bg-[#FFB000]/15 text-[#B45309]',
    green: 'bg-[#16A34A]/10 text-[#16A34A]',
    red: 'bg-[#DC2626]/10 text-[#DC2626]',
    violet: 'bg-[#8B3FD1]/10 text-[#8B3FD1]',
    navy: 'bg-[#161B4D]/10 text-[#161B4D]',
  };
  return (
    <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 flex items-start justify-between gap-3">
      <div className="min-w-0">
        <p className="text-xs font-medium text-slate-500 uppercase tracking-wide truncate">{title}</p>
        <p className="mt-1.5 text-2xl font-bold text-[#161B4D] truncate">{value}</p>
        {subtitle && <p className="mt-1 text-xs text-slate-500 truncate">{subtitle}</p>}
      </div>
      {Icon && (
        <div className={`p-2.5 rounded-xl shrink-0 ${accentMap[accent] || accentMap.orange}`}>
          <Icon className="w-5 h-5" />
        </div>
      )}
    </div>
  );
}

export function StatusBadge({ value }) {
  const v = String(value || '').toUpperCase();
  let cls = 'bg-slate-100 text-slate-700';
  if (['ACTIVE', 'OPEN', 'WON', 'APPROVED', 'COMPLETED', 'HEALTHY', 'UP', 'RESOLVED', 'LOW', 'TRUE'].includes(v)) {
    cls = 'bg-[#16A34A]/10 text-[#16A34A]';
  } else if (['SUSPENDED', 'BLOCKED', 'LOST', 'REJECTED', 'CRITICAL', 'HIGH', 'DOWN', 'MAINTENANCE', 'FALSE'].includes(v)) {
    cls = 'bg-[#DC2626]/10 text-[#DC2626]';
  } else if (['LOCKED', 'PENDING', 'PENDING_APPROVAL', 'UNDER_REVIEW', 'MEDIUM', 'SELF_EXCLUDED'].includes(v)) {
    cls = 'bg-[#FFB000]/15 text-[#B45309]';
  } else if (['SETTLED', 'VIOLET', 'ADMIN_CREDIT', 'ADMIN_DEBIT'].includes(v)) {
    cls = 'bg-[#8B3FD1]/10 text-[#8B3FD1]';
  }
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold ${cls}`}>
      {value || '—'}
    </span>
  );
}

export function LoadingState({ label = 'Loading data...' }) {
  return (
    <div className="bg-white rounded-[12px] p-10 shadow-sm border border-slate-100 flex flex-col items-center justify-center text-slate-500">
      <Loader2 className="w-7 h-7 animate-spin text-[#F58220] mb-2" />
      <p className="text-sm">{label}</p>
    </div>
  );
}

export function ErrorState({ message = 'Something went wrong.', onRetry }) {
  return (
    <div className="bg-white rounded-[12px] p-6 shadow-sm border border-red-200 flex items-center justify-between gap-4">
      <div className="flex items-center gap-3 text-[#DC2626]">
        <AlertCircle className="w-5 h-5 shrink-0" />
        <p className="text-sm font-medium">{message}</p>
      </div>
      {onRetry && (
        <button
          onClick={onRetry}
          className="px-3 py-1.5 rounded-lg bg-[#F58220] text-white text-xs font-semibold hover:bg-[#e07316]"
        >
          Retry
        </button>
      )}
    </div>
  );
}

export function EmptyState({ message = 'No records found.' }) {
  return (
    <div className="bg-white rounded-[12px] p-10 shadow-sm border border-slate-100 flex flex-col items-center justify-center text-slate-400">
      <Inbox className="w-8 h-8 mb-2" />
      <p className="text-sm">{message}</p>
    </div>
  );
}

export function DataTable({ columns, rows, page = 0, totalPages = 1, totalElements = 0, onPageChange, emptyMessage }) {
  if (!rows || rows.length === 0) {
    return <EmptyState message={emptyMessage || 'No records match the current filters.'} />;
  }

  return (
    <div className="bg-white rounded-[12px] shadow-sm border border-slate-100 overflow-hidden">
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse text-sm">
          <thead>
            <tr className="bg-slate-50 border-b border-slate-200 text-xs font-semibold text-slate-500 uppercase">
              {columns.map((col) => (
                <th key={col.key} className="px-4 py-3 whitespace-nowrap">
                  {col.label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {rows.map((row, idx) => (
              <tr key={row.id || row.roundId || row.betId || row.userId || row.adminId || idx} className="hover:bg-slate-50/70">
                {columns.map((col) => (
                  <td key={col.key} className="px-4 py-3 whitespace-nowrap text-slate-700">
                    {col.render ? col.render(row) : (row[col.key] ?? '—')}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {onPageChange && (
        <div className="px-4 py-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
          <span>
            Page <strong>{page + 1}</strong> of <strong>{Math.max(1, totalPages)}</strong> ({totalElements} total)
          </span>
          <div className="flex items-center gap-2">
            <button
              disabled={page <= 0}
              onClick={() => onPageChange(page - 1)}
              className="p-1.5 rounded-lg border border-slate-200 disabled:opacity-40 hover:bg-slate-50"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              disabled={page + 1 >= totalPages}
              onClick={() => onPageChange(page + 1)}
              className="p-1.5 rounded-lg border border-slate-200 disabled:opacity-40 hover:bg-slate-50"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

export function ConfirmModal({ open, title, description, requireReason = true, confirmLabel = 'Confirm', onCancel, onConfirm }) {
  const [reason, setReason] = useState('');
  const [error, setError] = useState('');

  if (!open) return null;

  const handleSubmit = (e) => {
    e.preventDefault();
    if (requireReason && !reason.trim()) {
      setError('A reason is required for the audit log.');
      return;
    }
    setError('');
    const val = reason.trim();
    setReason('');
    onConfirm(val);
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
      <div className="bg-white rounded-[12px] max-w-md w-full p-5 shadow-xl">
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-lg font-bold text-[#161B4D]">{title}</h3>
          <button onClick={onCancel} className="p-1 text-slate-400 hover:text-slate-600">
            <X className="w-5 h-5" />
          </button>
        </div>
        {description && <p className="text-sm text-slate-600 mb-4">{description}</p>}
        <form onSubmit={handleSubmit} className="space-y-4">
          {requireReason && (
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Reason (Required for Audit Log)</label>
              <textarea
                rows={3}
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                placeholder="Enter reason for this action..."
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-[#F58220]"
              />
              {error && <p className="text-xs text-[#DC2626] mt-1">{error}</p>}
            </div>
          )}
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={onCancel}
              className="px-4 py-2 rounded-lg border border-slate-200 text-sm font-medium text-slate-600 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-4 py-2 rounded-lg bg-[#F58220] text-white text-sm font-semibold hover:bg-[#e07316]"
            >
              {confirmLabel}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
