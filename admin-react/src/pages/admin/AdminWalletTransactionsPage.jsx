import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Coins, TrendingDown, TrendingUp, Wallet } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatCard, StatusBadge, formatCredits, formatDateTime } from '../../admin/AdminComponents';

export default function AdminWalletTransactionsPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [type, setType] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page, size: 20 };
      if (type) params.type = type;
      const res = await adminApi.getTransactions(params);
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load transactions.');
    } finally {
      setLoading(false);
    }
  }, [page, type]);

  useEffect(() => {
    load();
  }, [load]);

  const summary = data?.summary;
  const pageData = data?.page;

  return (
    <AdminLayout
      title="Wallet & Transactions"
      subtitle="Immutable financial ledger across all player wallets"
      actions={
        <Link
          to="/admin/wallet-adjustments"
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold hover:bg-[#e07316]"
        >
          Wallet Adjustments <ArrowRight className="w-3.5 h-3.5" />
        </Link>
      }
    >
      {summary && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-4">
          <StatCard title="Total Wallet Balance" value={formatCredits(summary.totalWalletBalanceMinor)} icon={Wallet} accent="navy" />
          <StatCard title="Credits Today" value={formatCredits(summary.totalCreditsTodayMinor)} icon={TrendingUp} accent="green" />
          <StatCard title="Bet Debits Today" value={formatCredits(summary.totalBetDebitsTodayMinor)} icon={TrendingDown} accent="red" />
          <StatCard title="Payouts Today" value={formatCredits(summary.totalPayoutCreditsTodayMinor)} icon={Coins} accent="orange" />
          <StatCard title="Refunds Today" value={formatCredits(summary.totalRefundsTodayMinor)} accent="violet" />
          <StatCard title="Pending Adjustments" value={summary.pendingWalletAdjustments} accent="gold" />
        </div>
      )}

      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 flex items-center gap-3">
        <select
          value={type}
          onChange={(e) => { setPage(0); setType(e.target.value); }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="">All Transaction Types</option>
          <option value="DEMO_CREDIT">DEMO_CREDIT</option>
          <option value="BET_DEBIT">BET_DEBIT</option>
          <option value="WIN_CREDIT">WIN_CREDIT</option>
          <option value="BET_REFUND">BET_REFUND</option>
          <option value="ADMIN_CREDIT">ADMIN_CREDIT</option>
          <option value="ADMIN_DEBIT">ADMIN_DEBIT</option>
          <option value="BONUS_CREDIT">BONUS_CREDIT</option>
        </select>
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && pageData && (
        <DataTable
          columns={[
            { key: 'id', label: 'Tx ID', render: (t) => <span className="font-mono text-xs">{t.id.slice(0, 8)}...</span> },
            { key: 'username', label: 'User', render: (t) => <Link to={`/admin/users/${t.userId}`} className="text-[#F58220] font-semibold hover:underline">{t.username}</Link> },
            { key: 'type', label: 'Type', render: (t) => <StatusBadge value={t.type} /> },
            { key: 'amountMinor', label: 'Amount', render: (t) => formatCredits(t.amountMinor) },
            { key: 'balanceBeforeMinor', label: 'Before', render: (t) => formatCredits(t.balanceBeforeMinor) },
            { key: 'balanceAfterMinor', label: 'After', render: (t) => formatCredits(t.balanceAfterMinor) },
            { key: 'referenceId', label: 'Reference' },
            { key: 'initiatedBy', label: 'Initiated By', render: (t) => t.initiatedBy || 'SYSTEM' },
            { key: 'status', label: 'Status', render: (t) => <StatusBadge value={t.status || 'COMPLETED'} /> },
            { key: 'createdAt', label: 'Date', render: (t) => formatDateTime(t.createdAt) },
          ]}
          rows={pageData.content || []}
          page={pageData.page}
          totalPages={pageData.totalPages}
          totalElements={pageData.totalElements}
          onPageChange={setPage}
        />
      )}
    </AdminLayout>
  );
}
