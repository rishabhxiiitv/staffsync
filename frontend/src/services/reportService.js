import api from './api';

export const getPayrollSummary    = (year, month) => api.get('/reports/payroll/summary', { params: { year, month } }).then((r) => r.data);
export const getAttendanceSummary = (year, month) => api.get('/reports/attendance/summary', { params: { year, month } }).then((r) => r.data);
export const syncAttendance       = (year, month) => api.post('/reports/attendance/sync', null, { params: { year, month } }).then((r) => r.data);

export const downloadPayrollPdf = (year, month) =>
  api.get('/reports/payroll/pdf', { params: { year, month }, responseType: 'blob' }).then((r) => r.data);

export const downloadPayrollCsv = (year, month) =>
  api.get('/reports/payroll/csv', { params: { year, month }, responseType: 'blob' }).then((r) => r.data);

export const downloadAttendancePdf = (year, month) =>
  api.get('/reports/attendance/pdf', { params: { year, month }, responseType: 'blob' }).then((r) => r.data);

export const downloadAttendanceCsv = (year, month) =>
  api.get('/reports/attendance/csv', { params: { year, month }, responseType: 'blob' }).then((r) => r.data);
