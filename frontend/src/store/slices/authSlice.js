import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { login as loginApi } from '../../services/authService';

export const loginUser = createAsyncThunk('auth/login', async (credentials, { rejectWithValue }) => {
  try {
    const data = await loginApi(credentials);
    localStorage.setItem('ss_token', data.token);
    localStorage.setItem('ss_user', JSON.stringify(data.user));
    return data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Login failed');
  }
});

const storedUser = () => {
  try { return JSON.parse(localStorage.getItem('ss_user')); } catch { return null; }
};

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    user:    storedUser(),
    token:   localStorage.getItem('ss_token') || null,
    loading: false,
    error:   null,
  },
  reducers: {
    logout(state) {
      state.user  = null;
      state.token = null;
      localStorage.removeItem('ss_token');
      localStorage.removeItem('ss_user');
    },
    clearError(state) { state.error = null; },
    updateProfile(state, { payload }) {
      state.user = { ...state.user, ...payload };
      localStorage.setItem('ss_user', JSON.stringify(state.user));
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(loginUser.pending,   (s) => { s.loading = true; s.error = null; })
      .addCase(loginUser.fulfilled, (s, { payload }) => {
        s.loading = false;
        s.user    = payload.user;
        s.token   = payload.token;
      })
      .addCase(loginUser.rejected,  (s, { payload }) => { s.loading = false; s.error = payload; });
  },
});

export const { logout, clearError, updateProfile } = authSlice.actions;
export default authSlice.reducer;
