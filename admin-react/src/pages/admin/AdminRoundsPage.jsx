import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Download, Eye, Search } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi, triggerBlobDownload } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatCredits, formatDateTime } from '../../admin/AdminComponents';

export default function AdminRoundsPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState({ mode: '', status: '', resultNumber: '', periodNumber: '', from: '', to: '' });

  const loadRounds = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page, size: 20 };
      if (filters.mode) params.mode = filters.mode;
      if (filters.status) params.status = filters.status;
      if (filters.resultNumber !== '') params.resultNumber = filters.resultNumber;
      if (filters.periodNumber) params.periodNumber = filters.periodNumber;
      if (filters.from) params.from = new Date(filters.from).toISOString();
      if (filters.to) params.to = new Date(filters.to).toISOString();
      const res = await adminApi.getRounds(params);
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load rounds.');
    } finally {
      setLoading(false);
    }
  }, [page, filters]);

  useEffect(() => {
    loadRounds();
  }, [loadRounds]);

  const handleExport = async (roundId) => {
    const blob = await adminApi.exportRoundCsv(roundId);
    triggerBlobDownload(blob, `round-${roundId}.csv`);
  };

  const columns = [
    { key: 'periodNumber', label: 'Period', render: (r) => <span className="font-mono font-semibold">{r.periodNumber}</span> },
    { key: 'gameMode', label: 'Mode' },
    { key: 'opensAt', label: 'Open Time', render: (r) => formatDateTime(r.opensAt) },
    { key: 'bettingClosesAt', label: 'Bet Close', render: (r) => formatDateTime(r.bettingClosesAt) },
    { key: 'settledAt', label: 'Settled', render: (r) => formatDateTime(r.settledAt) },
    { key: 'resultNumber', label: 'Result', render: (r) => (r.resultNumber != null ? <span className="font-bold text-[#161B4D]">{r.resultNumber}</span> : '—') },
    { key: 'resultColors', label: 'Colors', render: (r) => (r.resultColors || []).join(', ') || '—' },
    { key: 'bigSmall', label: 'Big/Small', render: (r) => r.bigSmall || '—' },
    { key: 'totalBets', label: 'Bets' },
    { key: 'totalStakeMinor', label: 'Stake', render: (r) => formatCredits(r.totalStakeMinor) },
    { key: 'totalPayoutMinor', label: 'Payout', render: (r) => formatCredits(r.totalPayoutMinor) },
    { key: 'netRevenueMinor', label: 'Net Rev', render: (r) => formatCredits(r.netRevenueMinor) },
    { key: 'status', label: 'Status', render: (r) => <StatusBadge value={r.status} /> },
    { key: 'verified', label: 'Fairness', render: (r) => <StatusBadge value={r.verified ? 'TRUE' : 'PENDING'} /> },
    {
      key: 'action',
      label: 'Action',
      render: (r) => (
        <div className="flex items-center gap-2">
          <Link
            to={`/admin/rounds/${r.roundId}`}
            className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-[#161B4D] text-white text-xs font-semibold hover:bg-[#232a6e]"
          >
            <Eye className="w-3.5 h-3.5" /> View
          </Link>
          <button
            onClick={() => handleExport(r.roundId)}
            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50"
          >
            <Download className="w-3.5 h-3.5" />
          </button>
        </div>
      ),
    },
  ];

  return (
    <AdminLayout title="Round Management" subtitle="Read-only round history, fairness verification & CSV reports">
      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3">
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            type="text"
            placeholder="Period number..."
            value={filters.periodNumber}
            onChange={(e) => { setPage(0); setFilters({ ...filters, periodNumber: e.target.value }); }}
            className="w-full pl-9 pr-3 py-2 rounded-lg border border-slate-300 text-xs"
          />
        </div>
        <select
          value={filters.mode}
          onChange={(e) => { setPage(0); setFilters({ ...filters, mode: e.target.value }); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="">All Modes</option>
          <option value="LOTTERY_30S">Lottery 30s</option>
          <option value="LOTTERY_1M">Lottery 1Min</option>
          <option value="LOTTERY_3M">Lottery 3Min</option>
          <option value="LOTTERY_5M">Lottery 5Min</option>
        </select>
        <select
          value={filters.status}
          onChange={(e) => { setPage(0); setFilters({ ...filters, status: e.target.value }); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="">All Statuses</option>
          <option value="OPEN">OPEN</option>
          <option value="LOCKED">LOCKED</option>
          <option value="SETTLED">SETTLED</option>
          <option value="CANCELLED">CANCELLED</option>
        </select>
        <input
          type="number"
          min="0"
          max="9"
          placeholder="Result (0-9)"
          value={filters.resultNumber}
          onChange={(e) => { setPage(0); setFilters({ ...filters, resultNumber: e.target.value }); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        />
        <input
          type="date"
          value={filters.from}
          onChange={(e) => { setPage(0); setFilters({ ...filters, from: e.target.value }); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        />
        <input
          type="date"
          value={filters.to}
          onChange={(e) => { setPage(0); setFilters({ ...filters, to: e.target.value }); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        />
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={loadRounds} />}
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
