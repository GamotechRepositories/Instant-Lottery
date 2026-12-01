import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiClient, { extractApiError } from '../api/client';
import { useToastStore } from '../store/toastStore';
import {
  ArrowLeft,
  ShieldCheck,
  Users,
  Ticket,
  TrendingUp,
  Activity,
  Settings,
  RefreshCw,
} from 'lucide-react';

export default function AdminDashboardPage() {
  const addToast = useToastStore((s) => s.addToast);

  const [tab, setTab] = useState('ROUNDS');
  const [dashboard, setDashboard] = useState(null);
  const [rounds, setRounds] = useState([]);
  const [bets, setBets] = useState([]);
  const [betStatusFilter, setBetStatusFilter] = useState('');
  const [transactions, setTransactions] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [configPayload, setConfigPayload] = useState(null);
  const [savingConfig, setSavingConfig] = useState(false);

  const loadDashboard = async () => {
    try {
      const [dashRes, cfgRes] = await Promise.all([
        apiClient.get('/admin/dashboard'),
        apiClient.get('/admin/config'),
      ]);
      setDashboard(dashRes.data);
      setConfigPayload(cfgRes.data);
    } catch (err) {
      addToast(extractApiError(err).message, 'error');
    }
  };

  const loadTabData = async (activeTab = tab) => {
    try {
      if (activeTab === 'ROUNDS') {
        const res = await apiClient.get('/admin/rounds?page=0&size=25');
        setRounds(res.data.content || []);
      } else if (activeTab === 'BETS') {
        const query = betStatusFilter ? `&status=${betStatusFilter}` : '';
        const res = await apiClient.get(`/admin/bets?page=0&size=25${query}`);
        setBets(res.data.content || []);
      } else if (activeTab === 'TXS') {
        const res = await apiClient.get('/admin/transactions?page=0&size=25');
        setTransactions(res.data.content || []);
      } else if (activeTab === 'AUDIT') {
        const res = await apiClient.get('/admin/audit-logs?page=0&size=25');
        setAuditLogs(res.data.content || []);
      }
    } catch (err) {
      addToast(extractApiError(err).message, 'error');
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  useEffect(() => {
    loadTabData(tab);
  }, [tab, betStatusFilter]);

  const handleSaveConfig = async (e) => {
    e.preventDefault();
    if (!configPayload) return;
    setSavingConfig(true);
    try {
      const res = await apiClient.put('/admin/config', {
        gameConfig: configPayload.gameConfig,
        gameModes: configPayload.gameModes.map((m) => ({
          code: m.code,
          roundDurationSeconds: Number(m.roundDurationSeconds),
          bettingCloseOffsetSeconds: Number(m.bettingCloseOffsetSeconds),
          active: Boolean(m.active),
        })),
      });
      setConfigPayload(res.data);
      addToast('Future game configuration saved & audited.', 'success');
      loadDashboard();
    } catch (err) {
      addToast(extractApiError(err).message, 'error');
    } finally {
      setSavingConfig(false);
    }
  };

  const updateField = (field, value) => {
    setConfigPayload((prev) => ({
      ...prev,
      gameConfig: { ...prev.gameConfig, [field]: value },
    }));
  };

  const updateMultiplier = (key, value) => {
    setConfigPayload((prev) => ({
      ...prev,
      gameConfig: {
        ...prev.gameConfig,
        multipliers: { ...prev.gameConfig.multipliers, [key]: Number(value) },
      },
    }));
  };

  return (
    <div className="min-h-screen p-4 md:p-6 max-w-6xl mx-auto space-y-5 bg-[#f5f6fa]">
      <header className="flex flex-wrap items-center justify-between gap-3 bg-gradient-to-r from-orange-600 to-amber-500 text-white rounded-2xl px-5 py-3.5 shadow-md">
        <div className="flex items-center gap-3">
          <Link to="/" className="flex items-center gap-1.5 text-xs text-white/95 hover:text-white font-medium">
            <ArrowLeft className="w-4 h-4" />
            <span>Back to Game</span>
          </Link>
          <h1 className="text-lg font-bold flex items-center gap-2">
            <ShieldCheck className="w-5 h-5" />
            Admin Operations Dashboard
          </h1>
        </div>

        <button
          type="button"
          onClick={() => {
            loadDashboard();
            loadTabData(tab);
          }}
          className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white/20 hover:bg-white/30 text-xs font-semibold text-white"
        >
          <RefreshCw className="w-3.5 h-3.5" />
          Refresh
        </button>
      </header>

      {/* KPI Cards */}
      {dashboard && (
        <section className="grid grid-cols-2 md:grid-cols-5 gap-3">
          <KpiCard icon={Users} label="Active Users" value={dashboard.activeUsers} />
          <KpiCard icon={Ticket} label="Bets Today" value={dashboard.totalBetsToday} />
          <KpiCard
            icon={TrendingUp}
            label="Payouts Today"
            value={`${Number(dashboard.totalPayoutsTodayMinor).toLocaleString()}`}
          />
          <KpiCard
            icon={TrendingUp}
            label="Game Margin"
            value={`${Number(dashboard.gameMarginTodayMinor).toLocaleString()}`}
          />
          <KpiCard icon={Activity} label="Active Rounds" value={dashboard.activeRounds} />
        </section>
      )}

      {/* Navigation Tabs */}
      <div className="flex flex-wrap gap-2 bg-white p-1.5 rounded-2xl border border-slate-100 shadow-sm">
        {[
          ['ROUNDS', 'Rounds & Fairness'],
          ['BETS', 'Bet Records'],
          ['TXS', 'Wallet Transactions'],
          ['CONFIG', 'Future Config'],
          ['AUDIT', 'Audit Logs'],
        ].map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`px-4 py-2 rounded-xl text-xs font-bold transition ${
              tab === id
                ? 'bg-gradient-to-r from-orange-600 to-amber-500 text-white shadow-sm'
                : 'text-slate-600 hover:bg-orange-50'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* Tab Content */}
      <section className="rounded-2xl bg-white border border-slate-100 p-4 overflow-x-auto shadow-sm">
        {tab === 'ROUNDS' && (
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="text-slate-400 border-b border-slate-100">
                <th className="py-2">Period</th>
                <th className="py-2">Mode</th>
                <th className="py-2">Status</th>
                <th className="py-2">Result</th>
                <th className="py-2">Provably Fair</th>
                <th className="py-2">Seed Hash</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {rounds.map((r) => (
                <tr key={r.roundId}>
                  <td className="py-2 font-mono text-slate-800">{r.periodNumber}</td>
                  <td className="py-2 text-slate-600">{r.gameMode}</td>
                  <td className="py-2 text-slate-600">{r.status}</td>
                  <td className="py-2 font-bold text-slate-900">{r.resultNumber ?? '—'}</td>
                  <td className="py-2">
                    {r.status === 'SETTLED' ? (
                      <span className={r.verified ? 'text-emerald-600 font-bold' : 'text-rose-600'}>
                        {r.verified ? 'VERIFIED' : 'FAILED'}
                      </span>
                    ) : (
                      <span className="text-slate-400">COMMITTED</span>
                    )}
                  </td>
                  <td className="py-2 font-mono text-[11px] text-slate-400 truncate max-w-[180px]">
                    {r.serverSeedHash}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}

        {tab === 'BETS' && (
          <div className="space-y-3">
            <div className="flex items-center gap-2 text-xs">
              <span className="text-slate-500">Filter status:</span>
              <select
                value={betStatusFilter}
                onChange={(e) => setBetStatusFilter(e.target.value)}
                className="rounded-lg bg-slate-50 border border-slate-200 px-2.5 py-1 text-slate-800"
              >
                <option value="">All</option>
                <option value="PENDING">PENDING</option>
                <option value="WON">WON</option>
                <option value="LOST">LOST</option>
                <option value="REFUNDED">REFUNDED</option>
              </select>
            </div>
            <table className="w-full text-xs text-left">
              <thead>
                <tr className="text-slate-400 border-b border-slate-100">
                  <th className="py-2">User</th>
                  <th className="py-2">Period</th>
                  <th className="py-2">Pick</th>
                  <th className="py-2">Stake</th>
                  <th className="py-2">Status</th>
                  <th className="py-2">Payout</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {bets.map((b) => (
                  <tr key={b.betId}>
                    <td className="py-2 text-slate-800">{b.username}</td>
                    <td className="py-2 font-mono text-slate-600">{b.periodNumber}</td>
                    <td className="py-2 text-slate-700">
                      {b.selectionType}
                      {b.selectedNumber !== null ? ` #${b.selectedNumber}` : ''}
                    </td>
                    <td className="py-2 text-slate-700">{b.stakeMinor.toLocaleString()}</td>
                    <td className="py-2 text-slate-600">{b.status}</td>
                    <td className="py-2 text-emerald-600 font-semibold">{b.payoutMinor.toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {tab === 'TXS' && (
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="text-slate-400 border-b border-slate-100">
                <th className="py-2">User</th>
                <th className="py-2">Type</th>
                <th className="py-2">Amount</th>
                <th className="py-2">Balance After</th>
                <th className="py-2">Time</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {transactions.map((tx) => (
                <tr key={tx.id}>
                  <td className="py-2 text-slate-800">{tx.username}</td>
                  <td className="py-2 text-slate-600">{tx.type}</td>
                  <td className={`py-2 font-bold ${tx.amountMinor >= 0 ? 'text-emerald-600' : 'text-amber-600'}`}>
                    {tx.amountMinor.toLocaleString()}
                  </td>
                  <td className="py-2 text-slate-700">{tx.balanceAfterMinor.toLocaleString()}</td>
                  <td className="py-2 text-slate-400">{new Date(tx.createdAt).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}

        {tab === 'CONFIG' && configPayload && (
          <form onSubmit={handleSaveConfig} className="space-y-5 max-w-2xl">
            <div className="flex items-center justify-between rounded-xl bg-amber-50 border border-amber-200 p-3.5">
              <div>
                <div className="font-bold text-sm text-slate-800 flex items-center gap-2">
                  <Settings className="w-4 h-4 text-orange-600" />
                  Maintenance Mode
                </div>
                <div className="text-xs text-slate-500">
                  Pauses new bets and new round creation without affecting already-open rounds.
                </div>
              </div>
              <input
                type="checkbox"
                checked={configPayload.gameConfig.maintenanceMode}
                onChange={(e) => updateField('maintenanceMode', e.target.checked)}
                className="w-5 h-5 accent-orange-500"
              />
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs">
              <div>
                <label className="block text-slate-600 mb-1">Min Bet (credits)</label>
                <input
                  type="number"
                  value={configPayload.gameConfig.minBetMinor}
                  onChange={(e) => updateField('minBetMinor', Number(e.target.value))}
                  className="w-full rounded-xl bg-slate-50 border border-slate-200 px-3 py-2 text-slate-900"
                />
              </div>
              <div>
                <label className="block text-slate-600 mb-1">Max Bet (credits)</label>
                <input
                  type="number"
                  value={configPayload.gameConfig.maxBetMinor}
                  onChange={(e) => updateField('maxBetMinor', Number(e.target.value))}
                  className="w-full rounded-xl bg-slate-50 border border-slate-200 px-3 py-2 text-slate-900"
                />
              </div>
              <div>
                <label className="block text-slate-600 mb-1">Max Win / Round</label>
                <input
                  type="number"
                  value={configPayload.gameConfig.maxWinPerRoundMinor}
                  onChange={(e) => updateField('maxWinPerRoundMinor', Number(e.target.value))}
                  className="w-full rounded-xl bg-slate-50 border border-slate-200 px-3 py-2 text-slate-900"
                />
              </div>
            </div>

            <div>
              <h3 className="text-xs font-bold text-orange-600 uppercase mb-2">Payout Multipliers</h3>
              <div className="grid grid-cols-2 md:grid-cols-4 gap-3 text-xs">
                {Object.entries(configPayload.gameConfig.multipliers).map(([key, val]) => (
                  <div key={key}>
                    <label className="block text-slate-500 mb-1">{key}</label>
                    <input
                      type="number"
                      step="0.01"
                      value={val}
                      onChange={(e) => updateMultiplier(key, e.target.value)}
                      className="w-full rounded-xl bg-slate-50 border border-slate-200 px-3 py-1.5 text-slate-900"
                    />
                  </div>
                ))}
              </div>
            </div>

            <button
              type="submit"
              disabled={savingConfig}
              className="px-6 py-2.5 rounded-full bg-gradient-to-r from-orange-600 to-amber-500 hover:from-orange-500 hover:to-amber-400 text-xs font-bold text-white shadow disabled:opacity-50"
            >
              {savingConfig ? 'Saving...' : 'Save Future Configuration'}
            </button>
          </form>
        )}

        {tab === 'AUDIT' && (
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="text-slate-400 border-b border-slate-100">
                <th className="py-2">Action</th>
                <th className="py-2">Entity</th>
                <th className="py-2">New Data</th>
                <th className="py-2">Time</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {auditLogs.map((a) => (
                <tr key={a.id}>
                  <td className="py-2 font-semibold text-orange-600">{a.action}</td>
                  <td className="py-2 text-slate-700">{a.entityType}</td>
                  <td className="py-2 font-mono text-[11px] text-slate-600 truncate max-w-xs">{a.newData}</td>
                  <td className="py-2 text-slate-400">{new Date(a.createdAt).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  );
}

function KpiCard({ icon: Icon, label, value }) {
  return (
    <div className="rounded-2xl bg-white border border-slate-100 p-3.5 shadow-sm">
      <div className="flex items-center gap-2 text-xs text-slate-500 mb-1">
        <Icon className="w-4 h-4 text-orange-500" />
        <span>{label}</span>
      </div>
      <div className="text-xl font-black text-slate-900">{value}</div>
    </div>
  );
}
