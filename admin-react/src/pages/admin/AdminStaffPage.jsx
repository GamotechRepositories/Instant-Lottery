import { useCallback, useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { UserPlus } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatDateTime } from '../../admin/AdminComponents';

const STAFF_ROLES = ['SUPER_ADMIN', 'GAME_MANAGER', 'FINANCE_ADMIN', 'SUPPORT_ADMIN', 'ANALYST', 'VIEWER'];

export default function AdminStaffPage() {
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const { register, handleSubmit, reset, formState: { isSubmitting } } = useForm({
    defaultValues: { role: 'SUPPORT_ADMIN', status: 'ACTIVE' },
  });

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getStaff({ page, size: 20 });
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load admin staff.');
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    load();
  }, [load]);

  const onCreate = async (values) => {
    setMsg('');
    setError('');
    try {
      await adminApi.createStaff(values);
      setMsg(`Admin staff "${values.username}" created.`);
      reset({ username: '', email: '', password: '', role: 'SUPPORT_ADMIN', status: 'ACTIVE', mobileNumber: '' });
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create staff.');
    }
  };

  const handleToggleStatus = async (staff) => {
    const next = staff.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    await adminApi.updateStaffStatus(staff.adminId, { status: next, reason: `Toggled to ${next}` });
    load();
  };

  const handleRoleChange = async (adminId, role) => {
    await adminApi.updateStaffRole(adminId, { role, reason: `Role changed to ${role}` });
    load();
  };

  return (
    <AdminLayout title="Admin Staff" subtitle="Manage role-based console operators (Super Admin only)">
      {msg && <div className="rounded-lg bg-[#16A34A]/10 border border-[#16A34A]/30 px-4 py-2.5 text-xs font-semibold text-[#16A34A]">{msg}</div>}
      {error && <ErrorState message={error} onRetry={load} />}

      <form onSubmit={handleSubmit(onCreate)} className="bg-white rounded-[12px] p-5 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3 items-end">
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Username</label>
          <input type="text" {...register('username', { required: true })} placeholder="manager1" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Email</label>
          <input type="email" {...register('email', { required: true })} placeholder="manager@site.com" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Password</label>
          <input type="password" {...register('password', { required: true, minLength: 8 })} placeholder="Min 8 chars" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Role</label>
          <select {...register('role')} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs">
            {STAFF_ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
          </select>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Mobile (Optional)</label>
          <input type="text" {...register('mobileNumber')} placeholder="+91..." className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs" />
        </div>
        <button disabled={isSubmitting} className="inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg bg-[#F58220] text-white text-xs font-semibold">
          <UserPlus className="w-3.5 h-3.5" /> Create Admin
        </button>
      </form>

      {loading && <LoadingState />}
      {!loading && data && (
        <DataTable
          columns={[
            { key: 'username', label: 'Name', render: (s) => <span className="font-semibold text-[#161B4D]">{s.username}</span> },
            { key: 'email', label: 'Email' },
            {
              key: 'role',
              label: 'Role',
              render: (s) => (
                <select
                  value={s.role === 'ADMIN' ? 'SUPER_ADMIN' : s.role}
                  onChange={(e) => handleRoleChange(s.adminId, e.target.value)}
                  className="rounded border border-slate-200 px-2 py-1 text-xs font-semibold"
                >
                  {STAFF_ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
                </select>
              ),
            },
            { key: 'status', label: 'Status', render: (s) => <StatusBadge value={s.status} /> },
            { key: 'twoFactorEnabled', label: '2FA', render: (s) => <StatusBadge value={s.twoFactorEnabled ? 'TRUE' : 'FALSE'} /> },
            { key: 'lastLoginAt', label: 'Last Login', render: (s) => formatDateTime(s.lastLoginAt) },
            { key: 'createdAt', label: 'Created', render: (s) => formatDateTime(s.createdAt) },
            {
              key: 'action',
              label: 'Action',
              render: (s) => (
                <button
                  onClick={() => handleToggleStatus(s)}
                  className="px-2.5 py-1 rounded-lg border border-slate-200 text-xs font-semibold hover:bg-slate-50"
                >
                  {s.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                </button>
              ),
            },
          ]}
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
