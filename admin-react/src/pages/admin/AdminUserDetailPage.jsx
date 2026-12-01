import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import {
  ConfirmModal,
  DataTable,
  ErrorState,
  LoadingState,
  StatCard,
  StatusBadge,
  formatCredits,
  formatDateTime,
} from '../../admin/AdminComponents';

export default function AdminUserDetailPage() {
  const { userId } = useParams();
  const [user, setUser] = useState(null);
  const [tab, setTab] = useState('OVERVIEW');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modalAction, setModalAction] = useState(null);
  const [noteText, setNoteText] = useState('');
  const [dailyLimit, setDailyLimit] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getUserDetail(userId);
      setUser(res);
      setDailyLimit(res.dailyBetLimitMinor ?? '');
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load user profile.');
    } finally {
      setLoading(false);
    }
  }, [userId]);

  useEffect(() => {
    load();
  }, [load]);

  const handleConfirmStatus = async (reason) => {
    await adminApi.updateUserStatus(userId, { status: modalAction.status, reason });
    setModalAction(null);
    load();
  };

  const handleAddNote = async (e) => {
    e.preventDefault();
    if (!noteText.trim()) return;
    await adminApi.addUserNote(userId, { noteType: 'SUPPORT', content: noteText.trim() });
    setNoteText('');
    load();
  };

  const handleSaveLimits = async (reason) => {
    await adminApi.updateUserLimits(userId, {
      dailyBetLimitMinor: dailyLimit ? Number(dailyLimit) : null,
      reason,
    });
    setModalAction(null);
    load();
  };

  return (
    <AdminLayout
      title={user ? `User: ${user.username}` : 'User Profile'}
      subtitle={user?.email || userId}
      actions={
        <Link to="/admin/users" className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50">
          <ArrowLeft className="w-3.5 h-3.5" /> Back
        </Link>
      }
    >
      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}

      {!loading && !error && user && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard title="Wallet Balance" value={formatCredits(user.walletBalanceMinor)} accent="orange" />
            <StatCard title="Total Bet Amount" value={formatCredits(user.totalBetAmountMinor)} subtitle={`${user.totalBets} bets`} accent="navy" />
            <StatCard title="Total Payout" value={formatCredits(user.totalPayoutMinor)} subtitle={`${user.totalWins} wins / ${user.totalLosses} losses`} accent="green" />
            <StatCard title="Status & Risk" value={user.status} subtitle={`Risk: ${user.riskLevel} (${user.riskScore})`} accent="violet" />
          </div>

          <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-2">
            {['OVERVIEW', 'BETS', 'WALLET', 'RISK_NOTES', 'ACTIONS'].map((t) => (
              <button
                key={t}
                onClick={() => setTab(t)}
                className={`px-3.5 py-2 rounded-lg text-xs font-semibold ${
                  tab === t ? 'bg-[#161B4D] text-white' : 'bg-white text-slate-600 border border-slate-200'
                }`}
              >
                {t.replace('_', ' ')}
              </button>
            ))}
          </div>

          {tab === 'OVERVIEW' && (
            <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
              <div><span className="text-slate-500">User ID:</span> <strong className="font-mono">{user.userId}</strong></div>
              <div><span className="text-slate-500">Status:</span> <StatusBadge value={user.status} /></div>
              <div><span className="text-slate-500">Registered:</span> <strong>{formatDateTime(user.createdAt)}</strong></div>
              <div><span className="text-slate-500">Last Login:</span> <strong>{formatDateTime(user.lastLoginAt)}</strong></div>
              <div><span className="text-slate-500">Last IP:</span> <strong className="font-mono">{user.lastLoginIp || '—'}</strong></div>
              <div><span className="text-slate-500">Daily Bet Limit:</span> <strong>{user.dailyBetLimitMinor ? formatCredits(user.dailyBetLimitMinor) : 'Unlimited'}</strong></div>
            </div>
          )}

          {tab === 'BETS' && (
            <DataTable
              columns={[
                { key: 'selectionType', label: 'Type' },
                { key: 'selectedNumber', label: 'Number', render: (b) => b.selectedNumber ?? '—' },
                { key: 'stakeMinor', label: 'Stake', render: (b) => formatCredits(b.stakeMinor) },
                { key: 'payoutMinor', label: 'Payout', render: (b) => formatCredits(b.payoutMinor) },
                { key: 'status', label: 'Status', render: (b) => <StatusBadge value={b.status} /> },
                { key: 'createdAt', label: 'Time', render: (b) => formatDateTime(b.createdAt) },
              ]}
              rows={user.betHistory || []}
            />
          )}

          {tab === 'WALLET' && (
            <DataTable
              columns={[
                { key: 'type', label: 'Type', render: (t) => <StatusBadge value={t.type} /> },
                { key: 'amountMinor', label: 'Amount', render: (t) => formatCredits(t.amountMinor) },
                { key: 'balanceAfterMinor', label: 'Balance After', render: (t) => formatCredits(t.balanceAfterMinor) },
                { key: 'referenceId', label: 'Reference' },
                { key: 'createdAt', label: 'Date', render: (t) => formatDateTime(t.createdAt) },
              ]}
              rows={user.walletHistory || []}
            />
          )}

          {tab === 'RISK_NOTES' && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-3">
                <h3 className="text-sm font-bold text-[#161B4D]">Support & Admin Notes</h3>
                <form onSubmit={handleAddNote} className="flex gap-2">
                  <input
                    type="text"
                    value={noteText}
                    onChange={(e) => setNoteText(e.target.value)}
                    placeholder="Add support note..."
                    className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-xs"
                  />
                  <button className="px-3 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold">Add</button>
                </form>
                <div className="space-y-2 max-h-64 overflow-y-auto">
                  {(user.notes || []).map((n) => (
                    <div key={n.id} className="p-3 rounded-lg bg-slate-50 text-xs">
                      <div className="flex justify-between text-slate-500 mb-1">
                        <span className="font-semibold text-[#161B4D]">{n.adminName || 'Admin'} ({n.noteType})</span>
                        <span>{formatDateTime(n.createdAt)}</span>
                      </div>
                      <p className="text-slate-700">{n.content}</p>
                    </div>
                  ))}
                </div>
              </div>

              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-3">
                <h3 className="text-sm font-bold text-[#161B4D]">Risk Flags</h3>
                {(user.riskFlags || []).length === 0 ? (
                  <p className="text-xs text-slate-400">No risk flags for this user.</p>
                ) : (
                  (user.riskFlags || []).map((f) => (
                    <div key={f.id} className="p-3 rounded-lg bg-red-50/50 border border-red-100 text-xs space-y-1">
                      <div className="flex justify-between">
                        <span className="font-bold text-[#DC2626]">{f.indicatorType}</span>
                        <StatusBadge value={f.status} />
                      </div>
                      <p className="text-slate-700">{f.description}</p>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}

          {tab === 'ACTIONS' && (
            <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-5">
              <div>
                <h3 className="text-sm font-bold text-[#161B4D] mb-2">Account Status Actions</h3>
                <div className="flex flex-wrap gap-2">
                  <button
                    onClick={() => setModalAction({ type: 'STATUS', status: 'ACTIVE', title: 'Reactivate Account' })}
                    className="px-3.5 py-2 rounded-lg bg-[#16A34A] text-white text-xs font-semibold"
                  >
                    Reactivate Account
                  </button>
                  <button
                    onClick={() => setModalAction({ type: 'STATUS', status: 'SUSPENDED', title: 'Suspend Account' })}
                    className="px-3.5 py-2 rounded-lg bg-[#FFB000] text-[#161B4D] text-xs font-semibold"
                  >
                    Suspend Account
                  </button>
                  <button
                    onClick={() => setModalAction({ type: 'STATUS', status: 'BLOCKED', title: 'Block Account' })}
                    className="px-3.5 py-2 rounded-lg bg-[#DC2626] text-white text-xs font-semibold"
                  >
                    Block Account
                  </button>
                </div>
              </div>

              <div className="pt-4 border-t border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-2">Daily Betting Limit (Minor Units)</h3>
                <div className="flex items-center gap-2 max-w-sm">
                  <input
                    type="number"
                    value={dailyLimit}
                    onChange={(e) => setDailyLimit(e.target.value)}
                    placeholder="e.g. 50000"
                    className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-xs"
                  />
                  <button
                    onClick={() => setModalAction({ type: 'LIMITS', title: 'Update Daily Bet Limit' })}
                    className="px-3.5 py-2 rounded-lg bg-[#161B4D] text-white text-xs font-semibold"
                  >
                    Save Limit
                  </button>
                </div>
              </div>
            </div>
          )}
        </>
      )}

      <ConfirmModal
        open={Boolean(modalAction)}
        title={modalAction?.title || 'Confirm Action'}
        onCancel={() => setModalAction(null)}
        onConfirm={(reason) => (modalAction?.type === 'LIMITS' ? handleSaveLimits(reason) : handleConfirmStatus(reason))}
      />
    </AdminLayout>
  );
}
