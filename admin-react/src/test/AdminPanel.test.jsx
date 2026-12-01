import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProtectedRoute from '../components/ProtectedRoute';
import AdminLayout from '../admin/AdminLayout';
import { ConfirmModal, DataTable } from '../admin/AdminComponents';
import AdminDashboardPage from '../pages/admin/AdminDashboardPage';
import AdminLiveMonitorPage from '../pages/admin/AdminLiveMonitorPage';
import { useAuthStore } from '../store/authStore';
import { adminApi } from '../admin/adminApi';

vi.mock('recharts', () => ({
  ResponsiveContainer: ({ children }) => <div data-testid="recharts-container">{children}</div>,
  BarChart: ({ children }) => <div>{children}</div>,
  AreaChart: ({ children }) => <div>{children}</div>,
  PieChart: ({ children }) => <div>{children}</div>,
  LineChart: ({ children }) => <div>{children}</div>,
  Bar: () => null,
  Area: () => null,
  Pie: () => null,
  Line: () => null,
  Cell: () => null,
  XAxis: () => null,
  YAxis: () => null,
  CartesianGrid: () => null,
  Tooltip: () => null,
  Legend: () => null,
}));

vi.mock('../admin/useAdminSocket', () => ({
  useAdminSocket: vi.fn(),
}));

describe('Admin Panel Frontend', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    useAuthStore.setState({ user: null, accessToken: null, refreshToken: null, isAuthenticated: false });
  });

  it('redirects unauthenticated users from admin routes to /admin/login', () => {
    render(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <Routes>
          <Route path="/admin/login" element={<div>Admin Login</div>} />
          <Route path="/admin/dashboard" element={<ProtectedRoute requireAdmin><div>Dashboard</div></ProtectedRoute>} />
        </Routes>
      </MemoryRouter>
    );
    expect(screen.getByText('Admin Login')).toBeInTheDocument();
  });

  it('redirects non-admin USER role to /', () => {
    useAuthStore.setState({ user: { username: 'p1', role: 'USER' }, isAuthenticated: true });
    render(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <Routes>
          <Route path="/" element={<div>Player Home</div>} />
          <Route path="/admin/dashboard" element={<ProtectedRoute requireAdmin><div>Dashboard</div></ProtectedRoute>} />
        </Routes>
      </MemoryRouter>
    );
    expect(screen.getByText('Player Home')).toBeInTheDocument();
  });

  it('shows role-filtered sidebar items for VIEWER vs SUPER_ADMIN', () => {
    useAuthStore.setState({ user: { username: 'viewer1', role: 'VIEWER' }, isAuthenticated: true });
    const { rerender } = render(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <AdminLayout title="Test"><div>Body</div></AdminLayout>
      </MemoryRouter>
    );
    expect(screen.getByText('Dashboard')).toBeInTheDocument();
    expect(screen.getByText('Reports & Analytics')).toBeInTheDocument();
    expect(screen.queryByText('Admin Staff')).not.toBeInTheDocument();

    useAuthStore.setState({ user: { username: 'admin', role: 'SUPER_ADMIN' }, isAuthenticated: true });
    rerender(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <AdminLayout title="Test"><div>Body</div></AdminLayout>
      </MemoryRouter>
    );
    expect(screen.getByText('Admin Staff')).toBeInTheDocument();
    expect(screen.getByText('Audit Logs')).toBeInTheDocument();
  });

  it('renders paginated DataTable and invokes onPageChange', () => {
    const onPageChange = vi.fn();
    render(
      <DataTable
        columns={[{ key: 'name', label: 'Name' }]}
        rows={[{ id: 1, name: 'Row 1' }]}
        page={0}
        totalPages={3}
        totalElements={25}
        onPageChange={onPageChange}
      />
    );
    expect(screen.getByText('Row 1')).toBeInTheDocument();
    const buttons = screen.getAllByRole('button');
    fireEvent.click(buttons[1]);
    expect(onPageChange).toHaveBeenCalledWith(1);
  });

  it('requires a reason in ConfirmModal before confirming config changes', () => {
    const onConfirm = vi.fn();
    render(
      <ConfirmModal open title="Publish Config" onCancel={vi.fn()} onConfirm={onConfirm} />
    );
    fireEvent.click(screen.getByText('Confirm'));
    expect(screen.getByText('A reason is required for the audit log.')).toBeInTheDocument();
    expect(onConfirm).not.toHaveBeenCalled();

    fireEvent.change(screen.getByPlaceholderText('Enter reason for this action...'), {
      target: { value: 'Update max bet' },
    });
    fireEvent.click(screen.getByText('Confirm'));
    expect(onConfirm).toHaveBeenCalledWith('Update max bet');
  });

  it('renders Dashboard KPIs and charts from API', async () => {
    useAuthStore.setState({ user: { username: 'admin', role: 'SUPER_ADMIN' }, isAuthenticated: true });
    vi.spyOn(adminApi, 'getDashboard').mockResolvedValue({
      activeUsersNow: 12,
      newUsersToday: 3,
      totalBetsToday: 45,
      grossBetAmountMinor: 90000,
      totalPayoutMinor: 50000,
      netRevenueMinor: 40000,
      marginPercentage: 44.44,
      currentOpenRounds: 4,
      suspiciousBetsCount: 1,
      pendingWalletAdjustments: 0,
      systemStatus: 'HEALTHY',
    });
    vi.spyOn(adminApi, 'getDashboardCharts').mockResolvedValue({
      hourlyBetVsPayout: [],
      dailyRevenue: [],
      gameModePerformance: [],
      topSelectedNumbers: [],
      colorDistribution: [],
      bigVsSmall: [],
      userRegistrations: [],
    });

    render(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <AdminDashboardPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('90,000')).toBeInTheDocument());
    expect(screen.getByText('Bet Amount vs Payout by Hour')).toBeInTheDocument();
  });

  it('renders Live Game Monitor modes and read-only guardrail', async () => {
    useAuthStore.setState({ user: { username: 'admin', role: 'SUPER_ADMIN' }, isAuthenticated: true });
    vi.spyOn(adminApi, 'getLiveRounds').mockResolvedValue([
      {
        gameMode: 'LOTTERY_30S',
        displayName: 'Lottery 30s',
        periodNumber: '202612010001',
        status: 'OPEN',
        remainingSeconds: 22,
        totalBetAmountMinor: 15000,
        totalPlayers: 4,
        greenBetTotalMinor: 5000,
        redBetTotalMinor: 5000,
        violetBetTotalMinor: 1000,
        bigBetTotalMinor: 2000,
        smallBetTotalMinor: 2000,
        numberDistribution: [],
        last10Results: [],
      },
    ]);

    render(
      <MemoryRouter initialEntries={['/admin/live-monitor']}>
        <AdminLiveMonitorPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Lottery 30s')).toBeInTheDocument());
    expect(screen.getByText(/strictly read-only/i)).toBeInTheDocument();
  });
});
