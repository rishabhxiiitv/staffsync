import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import * as svc from '../../services/attendanceService';

export const checkIn            = createAsyncThunk('attendance/checkIn',       (data, { rejectWithValue })  => svc.checkIn(data).catch((e) => rejectWithValue(e.response?.data?.message || 'Failed')));
export const checkOut           = createAsyncThunk('attendance/checkOut',      (_, { rejectWithValue })     => svc.checkOut().catch((e) => rejectWithValue(e.response?.data?.message || 'Failed')));
export const fetchTodayAtt      = createAsyncThunk('attendance/fetchToday',    (_, { rejectWithValue })     => svc.getTodayAttendance().catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchMyAttendance  = createAsyncThunk('attendance/fetchMy',       (params, { rejectWithValue }) => svc.getMyAttendance(params).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchTeamAttendance = createAsyncThunk('attendance/fetchTeam',    (date, { rejectWithValue })  => svc.getTeamAttendance(date).catch((e) => rejectWithValue(e.response?.data?.message)));

const attendanceSlice = createSlice({
  name: 'attendance',
  initialState: { today: null, myRecords: [], teamRecords: [], loading: false, error: null },
  reducers: { clearError(s) { s.error = null; } },
  extraReducers: (builder) => {
    const pending  = (s) => { s.loading = true; s.error = null; };
    const rejected = (s, { payload }) => { s.loading = false; s.error = payload; };
    builder
      .addCase(checkIn.pending,              pending)
      .addCase(checkIn.fulfilled,            (s, { payload }) => { s.loading = false; s.today = payload; })
      .addCase(checkIn.rejected,             rejected)
      .addCase(checkOut.pending,             pending)
      .addCase(checkOut.fulfilled,           (s, { payload }) => { s.loading = false; s.today = payload; })
      .addCase(checkOut.rejected,            rejected)
      .addCase(fetchTodayAtt.fulfilled,      (s, { payload }) => { s.today = payload; })
      .addCase(fetchMyAttendance.pending,    pending)
      .addCase(fetchMyAttendance.fulfilled,  (s, { payload }) => { s.loading = false; s.myRecords = payload; })
      .addCase(fetchMyAttendance.rejected,   rejected)
      .addCase(fetchTeamAttendance.pending,  pending)
      .addCase(fetchTeamAttendance.fulfilled,(s, { payload }) => { s.loading = false; s.teamRecords = payload; })
      .addCase(fetchTeamAttendance.rejected, rejected);
  },
});

export const { clearError } = attendanceSlice.actions;
export default attendanceSlice.reducer;
