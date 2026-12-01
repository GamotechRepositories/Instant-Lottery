import { create } from 'zustand';
import apiClient from '../api/client';

const savedUser = (() => {
  try {
    const raw = localStorage.getItem('il_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
})();

export const useAuthStore = create((set) => ({
  user: savedUser,
  accessToken: localStorage.getItem('il_access_token'),
  refreshToken: localStorage.getItem('il_refresh_token'),
  isAuthenticated: Boolean(localStorage.getItem('il_access_token')),

  setAuth: (authData) => {
    localStorage.setItem('il_access_token', authData.accessToken);
    localStorage.setItem('il_refresh_token', authData.refreshToken);
    localStorage.setItem('il_user', JSON.stringify(authData.user));
    set({
      user: authData.user,
      accessToken: authData.accessToken,
      refreshToken: authData.refreshToken,
      isAuthenticated: true,
    });
  },

  fetchMe: async () => {
    const res = await apiClient.get('/auth/me');
    localStorage.setItem('il_user', JSON.stringify(res.data));
    set({ user: res.data, isAuthenticated: true });
    return res.data;
  },

  logout: () => {
    localStorage.removeItem('il_access_token');
    localStorage.removeItem('il_refresh_token');
    localStorage.removeItem('il_user');
    set({
      user: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,
    });
  },
}));
