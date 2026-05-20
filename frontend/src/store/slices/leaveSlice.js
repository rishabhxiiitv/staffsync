import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import * as svc from '../../services/leaveService';

export const applyLeave         = createAsyncThunk('leave/apply',          (data, { rejectWithValue })   => svc.applyLeave(data).catch((e) => rejectWithValue(e.response?.data?.message || 'Failed')));
export const fetchMyLeaves      = createAsyncThunk('leave/fetchMy',        (params, { rejectWithValue }) => svc.getMyLeaves(params).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchMyBalance     = createAsyncThunk('leave/fetchBalance',   (_, { rejectWithValue })      => svc.getMyBalance().catch((e) => rejectWithValue(e.response?.data?.message)));
export const cancelLeave        = createAsyncThunk('leave/cancel',         (id, { rejectWithValue })     => svc.cancelLeave(id).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchTeamLeaves    = createAsyncThunk('leave/fetchTeam',      (params, { rejectWithValue }) => svc.getTeamLeaves(params).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchAllLeaves     = createAsyncThunk('leave/fetchAll',       (params, { rejectWithValue }) => svc.getAllLeaves(params).catch((e) => rejectWithValue(e.response?.data?.message)));
export const processLeave       = createAsyncThunk('leave/process',        ({ id, data }, { rejectWithValue }) => svc.processLeave(id, data).catch((e) => rejectWithValue(e.response?.data?.message)));

const leaveSlice = createSlice({
  name: 'leave',
  initialState: { myLeaves: null, balance: [], teamLeaves: null, allLeaves: null, loading: false, error: null },
  reducers: { clearError(s) { s.error = null; } },
  extraReducers: (builder) => {
    const pending  = (s) => { s.loading = true; s.error = null; };
    const rejected = (s, { payload }) => { s.loading = false; s.error = payload; };
    builder
      .addCase(applyLeave.pending,      pending)
      .addCase(applyLeave.fulfilled,    (s, { payload }) => {
        s.loading = false;
        if (s.myLeaves) s.myLeaves.content = [payload, ...s.myLeaves.content];
      })
      .addCase(applyLeave.rejected,     rejected)
      .addCase(fetchMyLeaves.pending,   pending)
      .addCase(fetchMyLeaves.fulfilled, (s, { payload }) => { s.loading = false; s.myLeaves = payload; })
      .addCase(fetchMyLeaves.rejected,  rejected)
      .addCase(fetchMyBalance.fulfilled, (s, { payload }) => { s.balance = payload; })
      .addCase(cancelLeave.fulfilled,   (s, { payload }) => {
        const update = (p) => p ? { ...p, content: p.content.map((l) => l.id === payload.id ? payload : l) } : p;
        s.myLeaves = update(s.myLeaves);
      })
      .addCase(fetchTeamLeaves.fulfilled,  (s, { payload }) => { s.loading = false; s.teamLeaves = payload; })
      .addCase(fetchAllLeaves.pending,     pending)
      .addCase(fetchAllLeaves.fulfilled,   (s, { payload }) => { s.loading = false; s.allLeaves = payload; })
      .addCase(fetchAllLeaves.rejected,    rejected)
      .addCase(processLeave.fulfilled,     (s, { payload }) => {
        const update = (p) => p ? { ...p, content: p.content.map((l) => l.id === payload.id ? payload : l) } : p;
        s.teamLeaves = update(s.teamLeaves);
        s.allLeaves  = update(s.allLeaves);
      });
  },
});

export const { clearError } = leaveSlice.actions;
export default leaveSlice.reducer;
