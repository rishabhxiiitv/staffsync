import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import * as svc from '../../services/payrollService';

export const fetchMyPayroll       = createAsyncThunk('payroll/fetchMy',      (year, { rejectWithValue })      => svc.getMyPayroll(year).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchEmployeePayroll = createAsyncThunk('payroll/fetchEmployee', ({ id, year }, { rejectWithValue }) => svc.getEmployeePayroll(id, year).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchAllPayroll      = createAsyncThunk('payroll/fetchAll',      (params, { rejectWithValue })    => svc.getAllPayroll(params).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchDeptPayroll     = createAsyncThunk('payroll/fetchDept',     (params, { rejectWithValue })    => svc.getDepartmentPayroll(params.year, params.month).catch((e) => rejectWithValue(e.response?.data?.message)));
export const runProcessMonthly    = createAsyncThunk('payroll/process',       ({ year, month }, { rejectWithValue }) => svc.processMonthly(year, month).catch((e) => rejectWithValue(e.response?.data?.message)));
export const runApproveMonthly    = createAsyncThunk('payroll/approve',       ({ year, month }, { rejectWithValue }) => svc.approveMonthly(year, month).catch((e) => rejectWithValue(e.response?.data?.message)));
export const runMarkPaid          = createAsyncThunk('payroll/markPaid',      (id, { rejectWithValue })        => svc.markPaid(id).catch((e) => rejectWithValue(e.response?.data?.message)));

const payrollSlice = createSlice({
  name: 'payroll',
  initialState: { myPayroll: [], allPayroll: null, deptPayroll: [], loading: false, processing: false, error: null },
  reducers: { clearError(s) { s.error = null; } },
  extraReducers: (builder) => {
    builder
      .addCase(fetchMyPayroll.pending,    (s) => { s.loading = true; })
      .addCase(fetchMyPayroll.fulfilled,  (s, { payload }) => { s.loading = false; s.myPayroll = payload; })
      .addCase(fetchMyPayroll.rejected,   (s, { payload }) => { s.loading = false; s.error = payload; })
      .addCase(fetchAllPayroll.pending,   (s) => { s.loading = true; })
      .addCase(fetchAllPayroll.fulfilled, (s, { payload }) => { s.loading = false; s.allPayroll = payload; })
      .addCase(fetchAllPayroll.rejected,  (s, { payload }) => { s.loading = false; s.error = payload; })
      .addCase(fetchDeptPayroll.fulfilled,(s, { payload }) => { s.deptPayroll = payload; })
      .addCase(runProcessMonthly.pending,  (s) => { s.processing = true; s.error = null; })
      .addCase(runProcessMonthly.fulfilled,(s, { payload }) => {
        s.processing = false;
        s.allPayroll = { content: payload, page: 0, totalElements: payload.length, totalPages: 1 };
      })
      .addCase(runProcessMonthly.rejected, (s, { payload }) => { s.processing = false; s.error = payload; })
      .addCase(runApproveMonthly.fulfilled,(s, { payload }) => {
        if (s.allPayroll) {
          s.allPayroll.content = s.allPayroll.content.map((p) =>
            p.status === 'DRAFT' ? { ...p, status: 'PROCESSED' } : p
          );
        }
      })
      .addCase(runMarkPaid.fulfilled, (s, { payload }) => {
        if (s.allPayroll) {
          s.allPayroll.content = s.allPayroll.content.map((p) => p.id === payload.id ? payload : p);
        }
        s.myPayroll = s.myPayroll.map((p) => p.id === payload.id ? payload : p);
      });
  },
});

export const { clearError } = payrollSlice.actions;
export default payrollSlice.reducer;
