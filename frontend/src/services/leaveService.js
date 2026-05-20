import api from './api';

export const applyLeave       = (data)         => api.post('/leave/apply', data).then((r) => r.data);
export const getMyLeaves      = (params)        => api.get('/leave/my', { params }).then((r) => r.data);
export const getMyBalance     = ()              => api.get('/leave/balance').then((r) => r.data);
export const getEmployeeBalance = (empId)       => api.get(`/leave/balance/${empId}`).then((r) => r.data);
export const cancelLeave      = (id)            => api.put(`/leave/${id}/cancel`).then((r) => r.data);
export const processLeave     = (id, data)      => api.put(`/leave/${id}/process`, data).then((r) => r.data);
export const getTeamLeaves    = (params)        => api.get('/leave/team', { params }).then((r) => r.data);
export const getAllLeaves      = (params)        => api.get('/leave/all', { params }).then((r) => r.data);
