import { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  Clock,
  Coins,
  RefreshCw,
  ShieldCheck,
  Ticket,
  TrendingUp,
  UserPlus,
  Users,
  Wallet,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { ErrorState, LoadingState, StatCard, formatCredits } from '../../admin/AdminComponents';
import { useAdminSocket } from '../../admin/useAdminSocket';

const COLOR_MAP = { GREEN: '#16A34A', RED: '#DC2626', VIOLET: '#8B3FD1', BIG: '#F58220', SMALL: '#161B4D' };

export default function AdminDashboardPage() {
  const [range, setRange] = useState('TODAY');
  const [mode, setMode] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [kpi, setKpi] = useState(null);
  const [charts, setCharts] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadData = useCallback(async () => {
    setError('');
    try {
      const params = { range };
      if (mode) params.mode = mode;
      if (range === 'CUSTOM' && from) params.from = new Date(from).toISOString();
      if (range === 'CUSTOM' && to) params.to = new Date(to).toISOString();
      const [d, c] = await Promise.all([adminApi.getDashboard(params), adminApi.getDashboardCharts(params)]);
      setKpi(d);
      setCharts(c);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load dashboard metrics.');
    } finally {
      setLoading(false);
    }
  }, [range, mode, from, to]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  useAdminSocket((evt) => {
    if (['BET_PLACED', 'ROUND_SETTLED', 'ROUND_OPEN', 'WALLET_UPDATED', 'RISK_FLAG_CREATED', 'MAINTENANCE_MODE_CHANGED'].includes(evt?.eventType)) {
      loadData();
    }
  });

  return (
    <AdminLayout
      title="Admin Dashboard"
      subtitle="Real-time operational overview, revenue analytics & risk indicators"
      actions={
        <button
          onClick={loadData}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 bg-white text-xs font-semibold text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className="w-3.5 h-3.5" /> Refresh
        </button>
      }
    >
      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 flex flex-wrap items-center gap-3">
        <div className="flex flex-wrap gap-1.5">
          {[
            { id: 'TODAY', label: 'Today' },
            { id: 'YESTERDAY', label: 'Yesterday' },
            { id: '7D', label: 'Last 7 Days' },
            { id: '30D', label: 'Last 30 Days' },
            { id: 'CUSTOM', label: 'Custom Range' },
          ].map((item) => (
            <button
              key={item.id}
              onClick={() => setRange(item.id)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors ${
                range === item.id ? 'bg-[#F58220] text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>

        {range === 'CUSTOM' && (
          <div className="flex items-center gap-2">
            <input
              type="date"
              value={from}
              onChange={(e) => setFrom(e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
            />
            <span className="text-xs text-slate-400">to</span>
            <input
              type="date"
              value={to}
              onChange={(e) => setTo(e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
            />
          </div>
        )}

        <select
          value={mode}
          onChange={(e) => setMode(e.target.value)}
          className="ml-auto rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700"
        >
          <option value="">All Game Modes</option>
          <option value="LOTTERY_30S">Lottery 30s</option>
          <option value="LOTTERY_1M">Lottery 1Min</option>
          <option value="LOTTERY_3M">Lottery 3Min</option>
          <option value="LOTTERY_5M">Lottery 5Min</option>
        </select>
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={loadData} />}

      {!loading && !error && kpi && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <StatCard title="Active Users Now" value={formatCredits(kpi.activeUsersNow)} icon={Users} accent="navy" />
            <StatCard title="New Users Today" value={formatCredits(kpi.newUsersToday)} icon={UserPlus} accent="orange" />
            <StatCard title="Total Bets" value={formatCredits(kpi.totalBetsToday)} icon={Ticket} accent="violet" />
            <StatCard title="Gross Bet Amount" value={formatCredits(kpi.grossBetAmountMinor)} icon={Coins} accent="gold" />
            <StatCard title="Total Payout" value={formatCredits(kpi.totalPayoutMinor)} icon={Wallet} accent="red" />
            <StatCard
              title="Net Game Revenue"
              value={formatCredits(kpi.netRevenueMinor)}
              subtitle={`Margin: ${kpi.marginPercentage ?? 0}%`}
              icon={TrendingUp}
              accent="green"
            />
            <StatCard title="Current Open Rounds" value={kpi.currentOpenRounds} icon={Clock} accent="orange" />
            <StatCard title="Suspicious Bets" value={kpi.suspiciousBetsCount} icon={AlertTriangle} accent="red" />
            <StatCard title="Pending Adjustments" value={kpi.pendingWalletAdjustments} icon={Activity} accent="gold" />
            <StatCard
              title="System Status"
              value={kpi.systemStatus}
              icon={ShieldCheck}
              accent={kpi.maintenanceMode ? 'red' : 'green'}
            />
          </div>

          {charts && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-4">Bet Amount vs Payout by Hour</h3>
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={charts.hourlyBetVsPayout || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="hour" tick={{ fontSize: 10 }} />
                      <YAxis tick={{ fontSize: 10 }} />
                      <Tooltip />
                      <Legend />
                      <Bar dataKey="betAmount" name="Bet Amount" fill="#F58220" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="payoutAmount" name="Payout" fill="#161B4D" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-4">Daily Net Revenue</h3>
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={charts.dailyRevenue || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="date" tick={{ fontSize: 10 }} />
                      <YAxis tick={{ fontSize: 10 }} />
                      <Tooltip />
                      <Area type="monotone" dataKey="netRevenue" name="Net Revenue" stroke="#16A34A" fill="#16A34A" fillOpacity={0.15} />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-4">Game Mode Performance</h3>
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={charts.gameModePerformance || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="mode" tick={{ fontSize: 10 }} />
                      <YAxis tick={{ fontSize: 10 }} />
                      <Tooltip />
                      <Legend />
                      <Bar dataKey="grossBet" name="Gross Bet" fill="#FFB000" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="netRevenue" name="Net Revenue" fill="#16A34A" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-4">Top Selected Numbers (0–9)</h3>
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={charts.topSelectedNumbers || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="number" tick={{ fontSize: 11 }} />
                      <YAxis tick={{ fontSize: 10 }} />
                      <Tooltip />
                      <Bar dataKey="stake" name="Total Stake" fill="#8B3FD1" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-4">Color Betting Distribution</h3>
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={charts.colorDistribution || []} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={85} label>
                        {(charts.colorDistribution || []).map((entry) => (
                          <Cell key={entry.name} fill={COLOR_MAP[entry.name] || '#F58220'} />
                        ))}
                      </Pie>
                      <Tooltip />
                      <Legend />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100">
                <h3 className="text-sm font-bold text-[#161B4D] mb-4">Big vs Small & User Registrations</h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={charts.bigVsSmall || []} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={65} label>
                        {(charts.bigVsSmall || []).map((entry) => (
                          <Cell key={entry.name} fill={COLOR_MAP[entry.name] || '#161B4D'} />
                        ))}
                      </Pie>
                      <Tooltip />
                      <Legend />
                    </PieChart>
                  </ResponsiveContainer>
                  <ResponsiveContainer width="100%" height="100%">
                    <LineChart data={charts.userRegistrations || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="date" tick={{ fontSize: 9 }} />
                      <YAxis tick={{ fontSize: 9 }} />
                      <Tooltip />
                      <Line type="monotone" dataKey="count" name="Registrations" stroke="#F58220" strokeWidth={2} />
                    </LineChart>
                  </ResponsiveContainer>
                </div>
              </div>
            </div>
          )}
        </>
      )}
    </AdminLayout>
  );
}
