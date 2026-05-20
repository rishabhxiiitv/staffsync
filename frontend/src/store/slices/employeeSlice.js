import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import * as svc from '../../services/employeeService';

export const fetchEmployees     = createAsyncThunk('employees/fetchAll',    (params, { rejectWithValue }) => svc.getEmployees(params).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchEmployee      = createAsyncThunk('employees/fetchOne',    (id, { rejectWithValue })     => svc.getEmployee(id).catch((e) => rejectWithValue(e.response?.data?.message)));
export const fetchMyProfile     = createAsyncThunk('employees/fetchMe',     (_, { rejectWithValue })      => svc.getMyProfile().catch((e) => rejectWithValue(e.response?.data?.message)));
export const createEmployee     = createAsyncThunk('employees/create',      (data, { rejectWithValue })   => svc.createEmployee(data).catch((e) => rejectWithValue(e.response?.data?.message)));
export const updateEmployee     = createAsyncThunk('employees/update',      ({ id, data }, { rejectWithValue }) => svc.updateEmployee(id, data).catch((e) => rejectWithValue(e.response?.data?.message)));
export const deactivateEmployee = createAsyncThunk('employees/deactivate',  (id, { rejectWithValue })     => svc.deactivateEmployee(id).catch((e) => rejectWithValue(e.response?.data?.message)));

const employeeSlice = createSlice({
  name: 'employees',
  initialState: { list: null, current: null, profile: null, loading: false, error: null },
  reducers: { clearError(s) { s.error = null; } },
  extraReducers: (builder) => {
    const pending  = (s) => { s.loading = true; s.error = null; };
    const rejected = (s, { payload }) => { s.loading = false; s.error = payload; };
    builder
      .addCase(fetchEmployees.pending,     pending)
      .addCase(fetchEmployees.fulfilled,   (s, { payload }) => { s.loading = false; s.list = payload; })
      .addCase(fetchEmployees.rejected,    rejected)
      .addCase(fetchEmployee.fulfilled,    (s, { payload }) => { s.current = payload; })
      .addCase(fetchMyProfile.fulfilled,   (s, { payload }) => { s.profile = payload; })
      .addCase(createEmployee.fulfilled,   (s, { payload }) => {
        if (s.list) s.list.content = [payload, ...s.list.content];
      })
      .addCase(updateEmployee.fulfilled,   (s, { payload }) => {
        if (s.list) s.list.content = s.list.content.map((e) => e.id === payload.id ? payload : e);
        if (s.current?.id === payload.id) s.current = payload;
      })
      .addCase(deactivateEmployee.fulfilled, (s, { payload: id }) => {
        if (s.list) s.list.content = s.list.content.filter((e) => e.id !== id);
      });
  },
});

export const { clearError } = employeeSlice.actions;
export default employeeSlice.reducer;
