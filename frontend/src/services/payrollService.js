import api from './api';

export const processMonthly    = (year, month) => api.post('/payroll/process', null, { params: { year, month } }).then((r) => r.data);
export const processEmployee   = (empId, year, month) => api.post(`/payroll/process/${empId}`, null, { params: { year, month } }).then((r) => r.data);
export const approveMonthly    = (year, month) => api.put('/payroll/approve', null, { params: { year, month } }).then((r) => r.data);
export const markPaid          = (id)          => api.put(`/payroll/${id}/paid`).then((r) => r.data);
export const getMyPayroll      = (year)        => api.get('/payroll/my', { params: { year } }).then((r) => r.data);
export const getEmployeePayroll = (id, year)   => api.get(`/payroll/employee/${id}`, { params: { year } }).then((r) => r.data);
export const getDepartmentPayroll = (year, month) => api.get('/payroll/department', { params: { year, month } }).then((r) => r.data);
export const getAllPayroll      = (params)      => api.get('/payroll/all', { params }).then((r) => r.data);
