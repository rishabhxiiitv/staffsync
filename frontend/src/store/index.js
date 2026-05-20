import { configureStore } from '@reduxjs/toolkit';
import authReducer       from './slices/authSlice';
import employeeReducer   from './slices/employeeSlice';
import departmentReducer from './slices/departmentSlice';
import leaveReducer      from './slices/leaveSlice';
import attendanceReducer from './slices/attendanceSlice';
import payrollReducer    from './slices/payrollSlice';

export const store = configureStore({
  reducer: {
    auth:       authReducer,
    employees:  employeeReducer,
    departments: departmentReducer,
    leave:      leaveReducer,
    attendance: attendanceReducer,
    payroll:    payrollReducer,
  },
});
