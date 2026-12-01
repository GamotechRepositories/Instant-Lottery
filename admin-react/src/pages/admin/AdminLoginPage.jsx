import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { Lock, ShieldCheck } from 'lucide-react';
import apiClient from '../../api/client';
import { useAuthStore } from '../../store/authStore';
import { isAdminRole } from '../../admin/adminPermissions';

export default function AdminLoginPage() {
  const navigate = useNavigate();
  const setAuth = useAuthStore((s) => s.setAuth);
  const [serverError, setServerError] = useState('');
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm();

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const res = await apiClient.post('/auth/login', values);
      if (!isAdminRole(res.data?.user?.role)) {
        setServerError('Access denied: This account does not have Admin Console privileges.');
        return;
      }
      setAuth(res.data);
      navigate('/admin/dashboard');
    } catch (err) {
      setServerError(err.response?.data?.message || 'Invalid admin credentials.');
    }
  };

  return (
    <div className="min-h-screen bg-[#161B4D] flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-white rounded-[12px] shadow-2xl p-7">
        <div className="flex items-center gap-3 mb-6">
          <div className="w-11 h-11 rounded-xl bg-[#F58220] flex items-center justify-center text-white font-black text-lg shadow">
            IL
          </div>
          <div>
            <h1 className="text-xl font-bold text-[#161B4D]">Instant Lottery Admin</h1>
            <p className="text-xs text-slate-500 flex items-center gap-1">
              <ShieldCheck className="w-3.5 h-3.5 text-[#16A34A]" /> Secure Operations Console
            </p>
          </div>
        </div>

        {serverError && (
          <div className="mb-4 rounded-lg bg-[#DC2626]/10 border border-[#DC2626]/30 px-3.5 py-2.5 text-xs font-medium text-[#DC2626]">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Username or Email</label>
            <input
              type="text"
              {...register('usernameOrEmail', { required: 'Username or email is required' })}
              placeholder="admin"
              className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#F58220]"
            />
            {errors.usernameOrEmail && (
              <p className="text-xs text-[#DC2626] mt-1">{errors.usernameOrEmail.message}</p>
            )}
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Password</label>
            <input
              type="password"
              {...register('password', { required: 'Password is required' })}
              placeholder="••••••••"
              className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#F58220]"
            />
            {errors.password && (
              <p className="text-xs text-[#DC2626] mt-1">{errors.password.message}</p>
            )}
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full flex items-center justify-center gap-2 rounded-lg bg-[#F58220] hover:bg-[#e07316] text-white font-semibold py-2.5 text-sm transition-colors disabled:opacity-60"
          >
            <Lock className="w-4 h-4" />
            {isSubmitting ? 'Signing in...' : 'Sign In to Admin Panel'}
          </button>
        </form>
      </div>
    </div>
  );
}
