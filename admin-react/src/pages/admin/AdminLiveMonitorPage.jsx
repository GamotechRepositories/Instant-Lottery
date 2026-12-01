import { useCallback, useEffect, useState } from 'react';
import { Radio, ShieldAlert, Users } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { ErrorState, LoadingState, StatusBadge, formatCredits } from '../../admin/AdminComponents';
import { useAdminSocket } from '../../admin/useAdminSocket';

export default function AdminLiveMonitorPage() {
  const [rounds, setRounds] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadLive = useCallback(async () => {
    setError('');
    try {
      const data = await adminApi.getLiveRounds();
      setRounds(data || []);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load live rounds.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadLive();
    const timer = setInterval(loadLive, 5000);
    return () => clearInterval(timer);
  }, [loadLive]);

  useAdminSocket((evt) => {
    if (['ROUND_TICK', 'ROUND_OPEN', 'ROUND_LOCKED', 'ROUND_SETTLED', 'BET_PLACED'].includes(evt?.eventType)) {
      loadLive();
    }
  });

  return (
    <AdminLayout
      title="Live Game Monitor"
      subtitle="Real-time WebSocket monitoring across all 4 game modes (Read-Only)"
      actions={
        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#16A34A]/10 text-[#16A34A] text-xs font-semibold">
          <Radio className="w-3.5 h-3.5 animate-pulse" /> LIVE STREAM
        </span>
      }
    >
      <div className="bg-[#161B4D] text-white rounded-[12px] px-4 py-3 flex items-center gap-3 text-xs">
        <ShieldAlert className="w-4 h-4 text-[#FFB000] shrink-0" />
        <span>
          Fairness Guardrail: Live and locked rounds are strictly read-only. Admins cannot alter results or reopen locked rounds.
        </span>
      </div>

      {loading && <LoadingState label="Connecting to live rounds..." />}
      {error && <ErrorState message={error} onRetry={loadLive} />}

      {!loading && !error && (
        <div className="grid grid-cols-1 xl:grid-cols-2 gap-5">
          {rounds.map((r) => (
            <div key={r.gameMode} className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-4">
              <div className="flex items-center justify-between gap-3">
                <div>
                  <h2 className="text-base font-bold text-[#161B4D]">{r.displayName}</h2>
                  <p className="text-xs text-slate-500">Period: <span className="font-mono font-semibold text-slate-700">{r.periodNumber || '—'}</span></p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge value={r.status} />
                  <span className="px-2.5 py-1 rounded-lg bg-[#F58220] text-white font-mono text-sm font-bold">
                    {r.remainingSeconds ?? 0}s
                  </span>
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 text-xs">
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-500">Total Bet Amount</p>
                  <p className="font-bold text-[#161B4D] text-sm mt-0.5">{formatCredits(r.totalBetAmountMinor)}</p>
                </div>
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-500 flex items-center gap-1"><Users className="w-3 h-3" /> Players</p>
                  <p className="font-bold text-[#161B4D] text-sm mt-0.5">{r.totalPlayers ?? 0}</p>
                </div>
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-500">Last Result</p>
                  <p className="font-bold text-[#F58220] text-sm mt-0.5">
                    {r.lastResult ? `#${r.lastResult.resultNumber} (${r.lastResult.bigSmall})` : '—'}
                  </p>
                </div>
              </div>

              <div className="grid grid-cols-5 gap-2 text-center text-xs">
                <div className="rounded-lg bg-[#16A34A]/10 p-2">
                  <p className="font-semibold text-[#16A34A]">Green</p>
                  <p className="font-bold text-[#161B4D]">{formatCredits(r.greenBetTotalMinor)}</p>
                </div>
                <div className="rounded-lg bg-[#DC2626]/10 p-2">
                  <p className="font-semibold text-[#DC2626]">Red</p>
                  <p className="font-bold text-[#161B4D]">{formatCredits(r.redBetTotalMinor)}</p>
                </div>
                <div className="rounded-lg bg-[#8B3FD1]/10 p-2">
                  <p className="font-semibold text-[#8B3FD1]">Violet</p>
                  <p className="font-bold text-[#161B4D]">{formatCredits(r.violetBetTotalMinor)}</p>
                </div>
                <div className="rounded-lg bg-[#F58220]/10 p-2">
                  <p className="font-semibold text-[#F58220]">Big</p>
                  <p className="font-bold text-[#161B4D]">{formatCredits(r.bigBetTotalMinor)}</p>
                </div>
                <div className="rounded-lg bg-[#161B4D]/10 p-2">
                  <p className="font-semibold text-[#161B4D]">Small</p>
                  <p className="font-bold text-[#161B4D]">{formatCredits(r.smallBetTotalMinor)}</p>
                </div>
              </div>

              <div className="h-36">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={r.numberDistribution || []}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                    <XAxis dataKey="number" tick={{ fontSize: 10 }} />
                    <YAxis tick={{ fontSize: 10 }} />
                    <Tooltip />
                    <Bar dataKey="stakeMinor" name="Stake" fill="#F58220" radius={[3, 3, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>

              <div>
                <p className="text-[11px] font-semibold text-slate-500 uppercase mb-1.5">Last 10 Results</p>
                <div className="flex flex-wrap gap-1.5">
                  {(r.last10Results || []).map((item) => (
                    <span
                      key={item.roundId}
                      title={`Period ${item.periodNumber}`}
                      className="w-7 h-7 rounded-full bg-[#161B4D] text-white text-xs font-bold flex items-center justify-center"
                    >
                      {item.resultNumber}
                    </span>
                  ))}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </AdminLayout>
  );
}
