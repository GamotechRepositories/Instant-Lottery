import { useCallback, useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import AdminLayout from '../../admin/AdminLayout';
import { adminApi } from '../../admin/adminApi';
import { DataTable, ErrorState, LoadingState, StatusBadge, formatDateTime } from '../../admin/AdminComponents';

export default function AdminAuditLogsPage() {
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);
  const [module, setModule] = useState('');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page, size: 20 };
      if (module) params.module = module;
      if (search) params.search = search;
      const res = await adminApi.getAuditLogs(params);
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load audit logs.');
    } finally {
      setLoading(false);
    }
  }, [page, module, search]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <AdminLayout title="Audit Logs" subtitle="Immutable log of all administrative actions (Read-Only)">
      <div className="bg-white rounded-[12px] p-4 shadow-sm border border-slate-100 grid grid-cols-1 sm:grid-cols-2 gap-3">
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            type="text"
            placeholder="Search admin, entity ID, or reason..."
            value={search}
            onChange={(e) => { setPage(0); setSearch(e.target.value); }}
            className="w-full pl-9 pr-3 py-2 rounded-lg border border-slate-300 text-xs"
          />
        </div>
        <select value={module} onChange={(e) => { setPage(0); setModule(e.target.value); }} className="rounded-lg border border-slate-300 px-3 py-2 text-xs">
          <option value="">All Modules</option>
          <option value="GAME_CONFIG">GAME_CONFIG</option>
          <option value="WALLET">WALLET</option>
          <option value="USERS">USERS</option>
          <option value="ROUNDS">ROUNDS</option>
          <option value="BETS">BETS</option>
          <option value="RISK">RISK</option>
          <option value="STAFF">STAFF</option>
          <option value="SYSTEM">SYSTEM</option>
        </select>
      </div>

      {loading && <LoadingState />}
      {error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && (
        <DataTable
          columns={[
            { key: 'adminName', label: 'Admin', render: (a) => <span className="font-semibold text-[#161B4D]">{a.adminName || a.adminId || 'SYSTEM'}</span> },
            { key: 'adminRole', label: 'Role', render: (a) => <StatusBadge value={a.adminRole} /> },
            { key: 'module', label: 'Module' },
            { key: 'action', label: 'Action' },
            { key: 'entityType', label: 'Entity' },
            { key: 'entityId', label: 'Entity ID', render: (a) => <span className="font-mono text-xs">{a.entityId?.slice(0, 12) || '—'}</span> },
            { key: 'reason', label: 'Reason' },
            { key: 'ipAddress', label: 'IP', render: (a) => <span className="font-mono text-xs">{a.ipAddress || '—'}</span> },
            { key: 'createdAt', label: 'Date', render: (a) => formatDateTime(a.createdAt) },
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
