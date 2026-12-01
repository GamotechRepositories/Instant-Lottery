import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('il_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let refreshPromise = null;

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry && !originalRequest.url?.includes('/auth/')) {
      const refreshToken = localStorage.getItem('il_refresh_token');
      if (refreshToken) {
        originalRequest._retry = true;
        try {
          if (!refreshPromise) {
            refreshPromise = axios.post(`${API_BASE_URL}/auth/refresh`, { refreshToken });
          }
          const res = await refreshPromise;
          refreshPromise = null;
          localStorage.setItem('il_access_token', res.data.accessToken);
          localStorage.setItem('il_refresh_token', res.data.refreshToken);
          originalRequest.headers.Authorization = `Bearer ${res.data.accessToken}`;
          return apiClient(originalRequest);
        } catch (refreshError) {
          refreshPromise = null;
          localStorage.removeItem('il_access_token');
          localStorage.removeItem('il_refresh_token');
          localStorage.removeItem('il_user');
          window.dispatchEvent(new Event('il:unauthorized'));
        }
      }
    }
    return Promise.reject(error);
  }
);

export function extractApiError(err) {
  if (err?.response?.data?.message) {
    return {
      code: err.response.data.code || 'API_ERROR',
      message: err.response.data.message,
      fieldErrors: err.response.data.fieldErrors || null,
    };
  }
  if (err?.code === 'ERR_NETWORK' || !err?.response) {
    return {
      code: 'NETWORK_ERROR',
      message: 'Network issue: unable to reach game server. Please check your connection.',
      fieldErrors: null,
    };
  }
  return {
    code: 'UNKNOWN_ERROR',
    message: err?.message || 'Unexpected error occurred',
    fieldErrors: null,
  };
}

export default apiClient;
