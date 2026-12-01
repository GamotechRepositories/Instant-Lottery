import { useCallback, useEffect, useState } from 'react';
import { Activity, Database, Radio, Save, Server } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { ErrorState, LoadingState, StatCard } from '../../admin/AdminComponents';

export default function AdminSettingsPage() {
  const [settings, setSettings] = useState(null);
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getSettings();
      setSettings(res.settings);
      setHealth(res.health);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load system settings.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleSave = async (e) => {
    e.preventDefault();
    setMsg('');
    const saved = await adminApi.updateSettings(settings);
    setSettings(saved);
    setMsg('System settings saved.');
  };

  return (
    <AdminLayout title="System Settings" subtitle="Platform defaults, rate limits & live health monitoring">
      {msg && <div className="rounded-lg bg-[#16A34A]/10 border border-[#16A34A]/30 px-4 py-2.5 text-xs font-semibold text-[#16A34A]">{msg}</div>}
      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}

      {!loading && !error && settings && health && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard title="Backend API" value={health.apiStatus} icon={Server} accent="green" />
            <StatCard title="Database" value={health.databaseStatus} icon={Database} accent="navy" />
            <StatCard title="WebSocket STOMP" value={health.webSocketStatus} icon={Radio} accent="orange" />
            <StatCard title="Round Scheduler" value={health.schedulerStatus} icon={Activity} accent="violet" />
          </div>

          <form onSubmit={handleSave} className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-[#161B4D]">Platform Configuration</h3>
              <button type="submit" className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold">
                <Save className="w-3.5 h-3.5" /> Save Settings
              </button>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 text-xs">
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Platform Name</label>
                <input type="text" value={settings.platformName || ''} onChange={(e) => setSettings({ ...settings, platformName: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Support Email</label>
                <input type="email" value={settings.supportEmail || ''} onChange={(e) => setSettings({ ...settings, supportEmail: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Support Phone</label>
                <input type="text" value={settings.supportPhone || ''} onChange={(e) => setSettings({ ...settings, supportPhone: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Default Currency</label>
                <input type="text" value={settings.defaultCurrency || ''} onChange={(e) => setSettings({ ...settings, defaultCurrency: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Timezone</label>
                <input type="text" value={settings.timezone || ''} onChange={(e) => setSettings({ ...settings, timezone: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
              </div>
              <div>
                <label className="block font-semibold text-slate-600 mb-1">Max Login Attempts</label>
                <input type="number" value={settings.maxLoginAttempts || 10} onChange={(e) => setSettings({ ...settings, maxLoginAttempts: Number(e.target.value) })} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
              </div>
            </div>
          </form>
        </>
      )}
    </AdminLayout>
  );
}
