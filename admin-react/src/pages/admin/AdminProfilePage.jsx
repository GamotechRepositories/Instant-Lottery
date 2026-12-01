import { useCallback, useEffect, useState } from 'react';
import { ShieldCheck } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { ErrorState, LoadingState, StatusBadge, formatDateTime } from '../../admin/AdminComponents';

export default function AdminProfilePage() {
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [msg, setMsg] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getProfile();
      setProfile(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load profile.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handlePassword = async (e) => {
    e.preventDefault();
    setMsg('');
    setError('');
    try {
      await adminApi.changePassword({ currentPassword, newPassword });
      setCurrentPassword('');
      setNewPassword('');
      setMsg('Password updated successfully.');
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to update password.');
    }
  };

  const handleToggle2FA = async () => {
    const res = await adminApi.toggle2FA(!profile.twoFactorEnabled);
    setProfile({ ...profile, twoFactorEnabled: res.twoFactorEnabled });
    setMsg(res.twoFactorEnabled ? `2FA enabled (Secret: ${res.twoFactorSecret})` : '2FA disabled.');
  };

  return (
    <AdminLayout title="My Profile" subtitle="Operator account details, password & optional 2FA">
      {msg && <div className="rounded-lg bg-[#16A34A]/10 border border-[#16A34A]/30 px-4 py-2.5 text-xs font-semibold text-[#16A34A]">{msg}</div>}
      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}

      {!loading && profile && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
          <div className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-3 text-xs">
            <h3 className="text-sm font-bold text-[#161B4D]">Account Information</h3>
            <div><span className="text-slate-500">Username:</span> <strong>{profile.username}</strong></div>
            <div><span className="text-slate-500">Email:</span> <strong>{profile.email}</strong></div>
            <div><span className="text-slate-500">Role:</span> <StatusBadge value={profile.role} /></div>
            <div><span className="text-slate-500">Status:</span> <StatusBadge value={profile.status} /></div>
            <div><span className="text-slate-500">Last Login:</span> <strong>{formatDateTime(profile.lastLoginAt)}</strong></div>
            <div className="pt-2">
              <button
                onClick={handleToggle2FA}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#161B4D] text-white text-xs font-semibold"
              >
                <ShieldCheck className="w-3.5 h-3.5" />
                {profile.twoFactorEnabled ? 'Disable 2FA' : 'Enable TOTP 2FA'}
              </button>
            </div>
          </div>

          <form onSubmit={handlePassword} className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 space-y-4">
            <h3 className="text-sm font-bold text-[#161B4D]">Change Password</h3>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Current Password</label>
              <input type="password" required value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">New Password</label>
              <input type="password" required minLength={8} value={newPassword} onChange={(e) => setNewPassword(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
            </div>
            <button type="submit" className="px-4 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold">
              Update Password
            </button>
          </form>
        </div>
      )}
    </AdminLayout>
  );
}
