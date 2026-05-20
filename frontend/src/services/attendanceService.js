import api from './api';

export const checkIn           = (data)         => api.post('/attendance/checkin', data).then((r) => r.data);
export const checkOut          = ()             => api.put('/attendance/checkout').then((r) => r.data);
export const getTodayAttendance = ()            => api.get('/attendance/today').then((r) => r.data);
export const getMyAttendance   = (params)       => api.get('/attendance/my', { params }).then((r) => r.data);
export const getTeamAttendance = (date)         => api.get('/attendance/team', { params: { date } }).then((r) => r.data);
export const getEmployeeAttendance = (id, params) => api.get(`/attendance/employee/${id}`, { params }).then((r) => r.data);
export const markAttendance    = (params)       => api.put('/attendance/mark', null, { params }).then((r) => r.data);
