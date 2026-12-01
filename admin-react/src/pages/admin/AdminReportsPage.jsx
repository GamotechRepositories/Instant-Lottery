import { useCallback, useEffect, useState } from 'react';
import { Download, Printer } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi, triggerBlobDownload } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatCredits } from '../../admin/AdminComponents';

export default function AdminReportsPage() {
  const [reportType, setReportType] = useState('DAILY');
  const [rows, setRows] = useState([]);
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [mode, setMode] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (from) params.from = new Date(from).toISOString();
      if (to) params.to = new Date(to).toISOString();
      if (mode) params.mode = mode;

      let res = [];
      if (reportType === 'DAILY') res = await adminApi.getDailyReport(params);
      else if (reportType === 'GAME_MODES') res = await adminApi.getGameModesReport(params);
      else if (reportType === 'USERS') res = await adminApi.getUsersReport(params);
      else if (reportType === 'WALLET') res = await adminApi.getWalletReport(params);
      setRows(res || []);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load report.');
    } finally {
      setLoading(false);
    }
  }, [reportType, from, to, mode]);

  useEffect(() => {
    load();
  }, [load]);

  const handleExport = async () => {
    const params = { type: reportType };
    if (from) params.from = new Date(from).toISOString();
    if (to) params.to = new Date(to).toISOString();
    if (mode) params.mode = mode;
    const blob = await adminApi.exportReportCsv(params);
    triggerBlobDownload(blob, `report-${reportType.toLowerCase()}.csv`);
  };

  const columnsMap = {
    DAILY: [
      { key: 'date', label: 'Date' },
      { key: 'totalBets', label: 'Total Bets' },
      { key: 'grossBetMinor', label: 'Gross Bet', render: (r) => formatCredits(r.grossBetMinor) },
      { key: 'totalPayoutMinor', label: 'Total Payout', render: (r) => formatCredits(r.totalPayoutMinor) },
      { key: 'netRevenueMinor', label: 'Net Revenue', render: (r) => formatCredits(r.netRevenueMinor) },
      { key: 'marginPercentage', label: 'Margin %', render: (r) => `${r.marginPercentage}%` },
    ],
    GAME_MODES: [
      { key: 'gameMode', label: 'Game Mode' },
      { key: 'totalBets', label: 'Total Bets' },
      { key: 'grossBetMinor', label: 'Gross Bet', render: (r) => formatCredits(r.grossBetMinor) },
      { key: 'totalPayoutMinor', label: 'Total Payout', render: (r) => formatCredits(r.totalPayoutMinor) },
      { key: 'netRevenueMinor', label: 'Net Revenue', render: (r) => formatCredits(r.netRevenueMinor) },
      { key: 'marginPercentage', label: 'Margin %', render: (r) => `${r.marginPercentage}%` },
    ],
    USERS: [
      { key: 'username', label: 'Username' },
      { key: 'status', label: 'Status', render: (r) => <StatusBadge value={r.status} /> },
      { key: 'totalBets', label: 'Bets' },
      { key: 'totalBetMinor', label: 'Total Bet', render: (r) => formatCredits(r.totalBetMinor) },
      { key: 'totalPayoutMinor', label: 'Total Payout', render: (r) => formatCredits(r.totalPayoutMinor) },
      { key: 'netProfitLossMinor', label: 'Net P/L', render: (r) => formatCredits(r.netProfitLossMinor) },
    ],
    WALLET: [
      { key: 'transactionType', label: 'Type', render: (r) => <StatusBadge value={r.transactionType} /> },
      { key: 'count', label: 'Transactions' },
      { key: 'totalAmountMinor', label: 'Total Volume', render: (r) => formatCredits(r.totalAmountMinor) },
    ],
  };

  return (
    <AdminLayout
      title="Reports & Analytics"
      subtitle="Financial, game mode, user P/L & wallet reports with CSV and print export"
      actions={
        <div className="flex gap-2">
          <button onClick={() => window.print()} className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50">
            <Printer className="w-3.5 h-3.5" /> Print / PDF
          </button>
          <button onClick={handleExport} className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-[#F58220] text-white text-xs font-semibold">
            <Download className="w-3.5 h-3.5" /> Export CSV
          </button>
        </div>
      }
    >
      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 flex flex-wrap items-center gap-3">
        {[
          { id: 'DAILY', label: 'Daily Game Report' },
          { id: 'GAME_MODES', label: 'Game Mode Report' },
          { id: 'USERS', label: 'User P/L Report' },
          { id: 'WALLET', label: 'Wallet Report' },
        ].map((t) => (
          <button
            key={t.id}
            onClick={() => setReportType(t.id)}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold ${
              reportType === t.id ? 'bg-[#161B4D] text-white' : 'bg-slate-100 text-slate-600'
            }`}
          >
            {t.label}
          </button>
        ))}

        <div className="ml-auto flex flex-wrap items-center gap-2">
          <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs" />
          <input type="date" value={to} onChange={(e) => setTo(e.target.value)} className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs" />
          <select value={mode} onChange={(e) => setMode(e.target.value)} className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs">
            <option value="">All Modes</option>
            <option value="LOTTERY_30S">Lottery 30s</option>
            <option value="LOTTERY_1M">Lottery 1Min</option>
            <option value="LOTTERY_3M">Lottery 3Min</option>
            <option value="LOTTERY_5M">Lottery 5Min</option>
          </select>
        </div>
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && (
        <>
          {(reportType === 'DAILY' || reportType === 'GAME_MODES') && rows.length > 0 && (
            <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={rows}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey={reportType === 'DAILY' ? 'date' : 'gameMode'} tick={{ fontSize: 10 }} />
                  <YAxis tick={{ fontSize: 10 }} />
                  <Tooltip />
                  <Bar dataKey="grossBetMinor" name="Gross Bet" fill="#F58220" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="netRevenueMinor" name="Net Revenue" fill="#16A34A" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
          <DataTable columns={columnsMap[reportType]} rows={rows} />
        </>
      )}
    </AdminLayout>
  );
}
