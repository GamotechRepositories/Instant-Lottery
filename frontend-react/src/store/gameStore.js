import { create } from 'zustand';
import apiClient from '../api/client';

const MODE_STORAGE_KEY = 'il_selected_mode';

export const GAME_MODES = [
  { code: 'LOTTERY_30S', label: 'Lottery 30s', shortLabel: '30s' },
  { code: 'LOTTERY_1M', label: 'Lottery 1Min', shortLabel: '1Min' },
  { code: 'LOTTERY_3M', label: 'Lottery 3Min', shortLabel: '3Min' },
  { code: 'LOTTERY_5M', label: 'Lottery 5Min', shortLabel: '5Min' },
];

export const MULTIPLIERS = {
  GREEN: 1.96,
  RED: 1.96,
  VIOLET: 4.41,
  NUMBER: 8.82,
  BIG: 1.96,
  SMALL: 1.96,
};

export function getSelectionKey(selectionType, selectedNumber = null) {
  return selectionType === 'NUMBER' ? `NUMBER:${selectedNumber}` : selectionType;
}

export const useGameStore = create((set, get) => ({
  selectedMode: localStorage.getItem(MODE_STORAGE_KEY) || 'LOTTERY_30S',
  currentRound: null,
  balanceMinor: 0,
  selectedBets: [], // [{ key, selectionType, selectedNumber }]
  unitStakeMinor: 100,
  quantityMultiplier: 1,
  lastResultEvent: null,
  wsConnected: false,

  setSelectedMode: (mode) => {
    localStorage.setItem(MODE_STORAGE_KEY, mode);
    set({ selectedMode: mode, selectedBets: [], lastResultEvent: null });
  },

  setCurrentRound: (round) => {
    const prev = get().currentRound;
    const roundChanged = prev && round && prev.roundId !== round.roundId;
    set({
      currentRound: round,
      selectedBets: roundChanged ? [] : get().selectedBets,
    });
  },

  setBalanceMinor: (balanceMinor) => set({ balanceMinor }),

  setWsConnected: (wsConnected) => set({ wsConnected }),

  setLastResultEvent: (lastResultEvent) => set({ lastResultEvent }),

  toggleSelection: (selectionType, selectedNumber = null) => {
    const key = getSelectionKey(selectionType, selectedNumber);
    const current = get().selectedBets;
    const exists = current.some((item) => item.key === key);
    if (exists) {
      set({ selectedBets: current.filter((item) => item.key !== key) });
    } else {
      set({ selectedBets: [...current, { key, selectionType, selectedNumber }] });
    }
  },

  clearSelections: () => set({ selectedBets: [] }),

  setUnitStakeMinor: (amount) => set({ unitStakeMinor: Math.max(0, Number(amount) || 0) }),

  setQuantityMultiplier: (qty) => set({ quantityMultiplier: qty }),

  fetchWalletBalance: async () => {
    const res = await apiClient.get('/wallet');
    set({ balanceMinor: res.data.availableBalanceMinor });
    return res.data;
  },

  fetchCurrentRound: async (mode) => {
    const targetMode = mode || get().selectedMode;
    const res = await apiClient.get(`/game/current-round?mode=${targetMode}`);
    get().setCurrentRound(res.data);
    return res.data;
  },
}));
