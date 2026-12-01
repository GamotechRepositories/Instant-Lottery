import { describe, it, expect, beforeEach, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import CountdownTimer from '../components/CountdownTimer';
import InstantLotteryPage from '../pages/InstantLotteryPage';
import { useGameStore } from '../store/gameStore';
import { useAuthStore } from '../store/authStore';
import { useToastStore } from '../store/toastStore';
import apiClient, { extractApiError } from '../api/client';

vi.mock('../hooks/useLotterySocket', () => ({
  useLotterySocket: () => {},
}));

vi.mock('../api/client', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    default: {
      get: vi.fn(),
      post: vi.fn(),
      put: vi.fn(),
    },
  };
});

describe('Instant Lottery Frontend', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    useToastStore.setState({ toasts: [] });
    useAuthStore.setState({
      user: { id: 'u1', username: 'player1', role: 'USER' },
      isAuthenticated: true,
    });
    useGameStore.setState({
      selectedMode: 'LOTTERY_30S',
      balanceMinor: 10000,
      selectedBets: [],
      unitStakeMinor: 100,
      quantityMultiplier: 1,
      lastResultEvent: null,
      wsConnected: true,
      currentRound: {
        roundId: 'r1',
        gameMode: 'LOTTERY_30S',
        periodNumber: '202612010001',
        status: 'OPEN',
        remainingSeconds: 22,
        bettingRemainingSeconds: 17,
      },
    });

    apiClient.get.mockImplementation((url) => {
      if (url.startsWith('/wallet')) {
        return Promise.resolve({ data: { availableBalanceMinor: 10000 } });
      }
      if (url.startsWith('/game/rounds/history')) {
        return Promise.resolve({
          data: {
            content: [
              {
                roundId: 'prev-1',
                periodNumber: '202612010000',
                resultNumber: 5,
                bigSmall: 'BIG',
                colors: ['GREEN', 'VIOLET'],
              },
            ],
            totalPages: 1,
          },
        });
      }
      return Promise.resolve({ data: {} });
    });
  });

  it('renders segmented countdown timer accurately', () => {
    render(<CountdownTimer seconds={75} />);
    expect(screen.getByLabelText('Countdown 01:15')).toBeInTheDocument();
  });

  it('opens BetPopupModal on choice click, calculates total amount, and cancels cleanly', () => {
    render(
      <MemoryRouter>
        <InstantLotteryPage />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole('button', { name: 'Number 7' }));
    expect(screen.getByText(/Select\s+7/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: '100' }));
    fireEvent.click(screen.getByRole('button', { name: 'X10' }));
    expect(screen.getByRole('button', { name: /Total Amount 1,000\.00/i })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Cancel/i }));
    expect(screen.queryByText(/Total Amount 1,000\.00/i)).not.toBeInTheDocument();
  });

  it('disables all betting controls and shows closing countdown overlay when round is locked', () => {
    useGameStore.setState({
      currentRound: {
        roundId: 'r1',
        gameMode: 'LOTTERY_30S',
        periodNumber: '202612010001',
        status: 'LOCKED',
        remainingSeconds: 4,
        bettingRemainingSeconds: 0,
      },
    });

    render(
      <MemoryRouter>
        <InstantLotteryPage />
      </MemoryRouter>
    );

    expect(screen.getByLabelText('Betting closing in 04 seconds')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Green/i })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Number 7' })).toBeDisabled();
    expect(screen.getByRole('button', { name: /Big/i })).toBeDisabled();
  });

  it('renders game history rows with period, number, big/small, and colors', async () => {
    render(
      <MemoryRouter>
        <InstantLotteryPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('202612010000')).toBeInTheDocument();
      expect(screen.getAllByText('Big').length).toBeGreaterThanOrEqual(2);
      expect(screen.getByTitle('GREEN')).toBeInTheDocument();
      expect(screen.getByTitle('VIOLET')).toBeInTheDocument();
    });
  });

  it('handles API errors cleanly on bet placement failure via BetPopupModal', async () => {
    apiClient.post.mockRejectedValueOnce({
      response: {
        data: {
          code: 'INSUFFICIENT_BALANCE',
          message: 'Insufficient credits. Available: 50, required: 100',
        },
      },
    });

    render(
      <MemoryRouter>
        <InstantLotteryPage />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole('button', { name: /Red/i }));
    fireEvent.click(screen.getByRole('button', { name: '100' }));
    fireEvent.click(screen.getByRole('button', { name: /Total Amount 100\.00/i }));

    await waitFor(() => {
      const toasts = useToastStore.getState().toasts;
      expect(toasts.some((t) => t.message.includes('Insufficient credits'))).toBe(true);
    });

    const netErr = extractApiError({ code: 'ERR_NETWORK' });
    expect(netErr.code).toBe('NETWORK_ERROR');
  });
});
