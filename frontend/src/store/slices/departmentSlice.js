import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import * as svc from '../../services/departmentService';

export const fetchDepartments     = createAsyncThunk('departments/fetchAll', (_, { rejectWithValue }) => svc.getDepartments().catch((e) => rejectWithValue(e.response?.data?.message)));
export const createDepartment     = createAsyncThunk('departments/create',   (data, { rejectWithValue }) => svc.createDepartment(data).catch((e) => rejectWithValue(e.response?.data?.message)));
export const updateDepartment     = createAsyncThunk('departments/update',   ({ id, data }, { rejectWithValue }) => svc.updateDepartment(id, data).catch((e) => rejectWithValue(e.response?.data?.message)));
export const deactivateDepartment = createAsyncThunk('departments/delete',   (id, { rejectWithValue }) => svc.deactivateDepartment(id).catch((e) => rejectWithValue(e.response?.data?.message)));

const departmentSlice = createSlice({
  name: 'departments',
  initialState: { list: [], loading: false, error: null },
  reducers: { clearError(s) { s.error = null; } },
  extraReducers: (builder) => {
    builder
      .addCase(fetchDepartments.pending,   (s) => { s.loading = true; })
      .addCase(fetchDepartments.fulfilled, (s, { payload }) => { s.loading = false; s.list = payload; })
      .addCase(fetchDepartments.rejected,  (s, { payload }) => { s.loading = false; s.error = payload; })
      .addCase(createDepartment.fulfilled, (s, { payload }) => { s.list = [payload, ...s.list]; })
      .addCase(updateDepartment.fulfilled, (s, { payload }) => {
        s.list = s.list.map((d) => d.id === payload.id ? payload : d);
      })
      .addCase(deactivateDepartment.fulfilled, (s, { payload: id }) => {
        s.list = s.list.filter((d) => d.id !== id);
      });
  },
});

export const { clearError } = departmentSlice.actions;
export default departmentSlice.reducer;
