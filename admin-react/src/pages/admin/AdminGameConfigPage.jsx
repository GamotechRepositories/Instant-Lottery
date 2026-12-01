import { useCallback, useEffect, useState } from 'react';
import { Power, Save, ShieldCheck } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { ConfirmModal, ErrorState, LoadingState, StatusBadge, formatDateTime } from '../../admin/AdminComponents';
import { useAuthStore } from '../../store/authStore';
import { normalizeAdminRole } from '../../admin/adminPermissions';

export default function AdminGameConfigPage() {
  const user = useAuthStore((s) => s.user);
  const isSuperAdmin = normalizeAdminRole(user?.role) === 'SUPER_ADMIN';

  const [payload, setPayload] = useState(null);
  const [form, setForm] = useState(null);
  const [effectiveFrom, setEffectiveFrom] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const [confirmType, setConfirmType] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getFullGameConfig();
      setPayload(res);
      setForm(res.gameConfig);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load game configuration.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleConfirm = async (reason) => {
    setMsg('');
    if (confirmType === 'CONFIG') {
      await adminApi.createConfigVersion({
        gameConfig: {
          ...form,
          minBetMinor: Number(form.minBetMinor),
          maxBetMinor: Number(form.maxBetMinor),
          maxWinPerRoundMinor: Number(form.maxWinPerRoundMinor),
        },
        effectiveFrom: effectiveFrom ? new Date(effectiveFrom).toISOString() : null,
        reason,
      });
      setMsg('New configuration version saved for future rounds.');
    } else if (confirmType === 'MAINTENANCE') {
      await adminApi.updateMaintenanceMode({
        maintenanceMode: !form.maintenanceMode,
        maintenanceMessage: 'Platform maintenance toggled from Game Configuration.',
        reason,
      });
      setMsg('Maintenance mode updated.');
    }
    setConfirmType(null);
    load();
  };

  const handleToggleMode = async (mode) => {
    await adminApi.updateGameMode(mode.code, {
      active: !mode.active,
      roundDurationSeconds: mode.roundDurationSeconds,
      bettingCloseOffsetSeconds: mode.bettingCloseOffsetSeconds,
      reason: `Toggled ${mode.code} active status`,
    });
    load();
  };

  return (
    <AdminLayout
      title="Game Configuration"
      subtitle="Versioned payout rules (future rounds only), game modes & maintenance"
      actions={
        isSuperAdmin && form && (
          <button
            onClick={() => setConfirmType('MAINTENANCE')}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold text-white ${
              form.maintenanceMode ? 'bg-[#16A34A]' : 'bg-[#DC2626]'
            }`}
          >
            <Power className="w-3.5 h-3.5" />
            {form.maintenanceMode ? 'Disable Maintenance Mode' : 'Enable Maintenance Mode'}
          </button>
        )
      }
    >
      {msg && <div className="rounded-lg bg-[#16A34A]/10 border border-[#16A34A]/30 px-4 py-2.5 text-xs font-semibold text-[#16A34A]">{msg}</div>}
      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}

      {!loading && !error && form && payload && (
        <>
          <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-4">
            <h3 className="text-sm font-bold text-[#161B4D]">A. Active Game Modes</h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
              {(payload.gameModes || []).map((m) => (
                <div key={m.code} className="rounded-xl border border-slate-200 p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-sm text-[#161B4D]">{m.displayName}</span>
                    <StatusBadge value={m.active ? 'ACTIVE' : 'SUSPENDED'} />
                  </div>
                  <p className="text-xs text-slate-500">
                    Duration: <strong>{m.roundDurationSeconds}s</strong> | Lock: <strong>{m.bettingCloseOffsetSeconds}s</strong>
                  </p>
                  <button
                    onClick={() => handleToggleMode(m)}
                    className="w-full py-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    {m.active ? 'Deactivate Mode' : 'Activate Mode'}
                  </button>
                </div>
              ))}
            </div>
          </div>

          <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-[#161B4D]">B. Payout Rules & Betting Limits (Applies to Future Rounds Only)</h3>
              <button
                onClick={() => setConfirmType('CONFIG')}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold hover:bg-[#e07316]"
              >
                <Save className="w-3.5 h-3.5" /> Save New Version
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 text-xs">
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Min Bet (Minor)</label>
                <input
                  type="number"
                  value={form.minBetMinor}
                  onChange={(e) => setForm({ ...form, minBetMinor: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Max Bet (Minor)</label>
                <input
                  type="number"
                  value={form.maxBetMinor}
                  onChange={(e) => setForm({ ...form, maxBetMinor: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Max Win / Round</label>
                <input
                  type="number"
                  value={form.maxWinPerRoundMinor}
                  onChange={(e) => setForm({ ...form, maxWinPerRoundMinor: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Effective From (Optional)</label>
                <input
                  type="datetime-local"
                  value={effectiveFrom}
                  onChange={(e) => setEffectiveFrom(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs pt-2">
              {Object.entries(form.multipliers || {}).map(([key, val]) => (
                <div key={key}>
                  <label className="block font-semibold text-slate-600 mb-1">{key}</label>
                  <input
                    type="number"
                    step="0.01"
                    value={val}
                    onChange={(e) =>
                      setForm({ ...form, multipliers: { ...form.multipliers, [key]: Number(e.target.value) } })
                    }
                    className="w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
              ))}
            </div>
          </div>

          <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-3">
            <h3 className="text-sm font-bold text-[#161B4D] flex items-center gap-2">
              <ShieldCheck className="w-4 h-4 text-[#16A34A]" /> C. Configuration Version History
            </h3>
            <div className="space-y-2 max-h-60 overflow-y-auto text-xs">
              {(payload.versions || []).map((v) => (
                <div key={v.id} className="p-3 rounded-lg bg-slate-50 flex items-center justify-between gap-4">
                  <div>
                    <span className="font-bold text-[#161B4D]">v{v.versionNumber}</span> — {v.reason || 'Configuration update'}
                  </div>
                  <span className="text-slate-500">Effective: {formatDateTime(v.effectiveFrom)}</span>
                </div>
              ))}
            </div>
          </div>
        </>
      )}

      <ConfirmModal
        open={Boolean(confirmType)}
        title={confirmType === 'MAINTENANCE' ? 'Toggle Maintenance Mode' : 'Publish New Configuration Version'}
        description={
          confirmType === 'MAINTENANCE'
            ? 'Enabling maintenance mode immediately pauses new bet placements.'
            : `Min Bet: ${form?.minBetMinor}, Max Bet: ${form?.maxBetMinor}, Max Win: ${form?.maxWinPerRoundMinor}. Applies to future rounds only.`
        }
        onCancel={() => setConfirmType(null)}
        onConfirm={handleConfirm}
      />
    </AdminLayout>
  );
}
