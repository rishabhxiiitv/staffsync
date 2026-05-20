import api from './api';

export const getEmployees = (params) => api.get('/employees', { params }).then((r) => r.data);
export const getEmployee  = (id)     => api.get(`/employees/${id}`).then((r) => r.data);
export const getMyProfile = ()       => api.get('/employees/me').then((r) => r.data);
export const createEmployee = (data) => api.post('/employees', data).then((r) => r.data);
export const updateEmployee = (id, data) => api.put(`/employees/${id}`, data).then((r) => r.data);
export const deactivateEmployee = (id)   => api.delete(`/employees/${id}`).then((r) => r.data);
