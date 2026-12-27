import api from './api';

export const authService = {
  login: (payload) => api.post('/auth/login', payload).then((r) => r.data),
  register: (payload) => api.post('/auth/register', payload).then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
  changePassword: (payload) => api.post('/auth/change-password', payload),
};

export const dashboardService = {
  getAdmin: () => api.get('/dashboard/admin').then((r) => r.data),
  getManager: () => api.get('/dashboard/manager').then((r) => r.data),
  getTechnician: () => api.get('/dashboard/technician').then((r) => r.data),
};

export const machineService = {
  list: (params) => api.get('/machines', { params }).then((r) => r.data),
  getById: (id) => api.get(`/machines/${id}`).then((r) => r.data),
  create: (payload) => api.post('/machines', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/machines/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/machines/${id}`),
  getFilters: () => api.get('/machines/filters').then((r) => r.data),
};

export const breakdownService = {
  list: (params) => api.get('/breakdowns', { params }).then((r) => r.data),
  getById: (id) => api.get(`/breakdowns/${id}`).then((r) => r.data),
  getByMachine: (machineId) => api.get(`/breakdowns/machine/${machineId}`).then((r) => r.data),
  create: (payload) => api.post('/breakdowns', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/breakdowns/${id}`, payload).then((r) => r.data),
};

export const technicianService = {
  list: (params) => api.get('/technicians', { params }).then((r) => r.data),
  getActive: () => api.get('/technicians/active').then((r) => r.data),
  getSpecializations: () => api.get('/technicians/specializations').then((r) => r.data),
  getById: (id) => api.get(`/technicians/${id}`).then((r) => r.data),
  getTasks: (id) => api.get(`/technicians/${id}/tasks`).then((r) => r.data),
  getHistory: (id) => api.get(`/technicians/${id}/history`).then((r) => r.data),
  create: (payload) => api.post('/technicians', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/technicians/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/technicians/${id}`),
};

export const taskService = {
  list: (params) => api.get('/maintenance-tasks', { params }).then((r) => r.data),
  getById: (id) => api.get(`/maintenance-tasks/${id}`).then((r) => r.data),
  create: (payload) => api.post('/maintenance-tasks', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/maintenance-tasks/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/maintenance-tasks/${id}`),
};

export const preventiveService = {
  list: (params) => api.get('/preventive-maintenance', { params }).then((r) => r.data),
  getUpcoming: () => api.get('/preventive-maintenance/upcoming').then((r) => r.data),
  getOverdue: () => api.get('/preventive-maintenance/overdue').then((r) => r.data),
  getById: (id) => api.get(`/preventive-maintenance/${id}`).then((r) => r.data),
  create: (payload) => api.post('/preventive-maintenance', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/preventive-maintenance/${id}`, payload).then((r) => r.data),
  complete: (id, payload) => api.post(`/preventive-maintenance/${id}/complete`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/preventive-maintenance/${id}`),
};

export const historyService = {
  getRecent: () => api.get('/history/recent').then((r) => r.data),
  getByMachine: (machineId) => api.get(`/history/machine/${machineId}`).then((r) => r.data),
  getByTechnician: (technicianId) => api.get(`/history/technician/${technicianId}`).then((r) => r.data),
};

export const reportService = {
  machines: (params) => api.get('/reports/machines', { params }).then((r) => r.data),
  breakdowns: (params) => api.get('/reports/breakdowns', { params }).then((r) => r.data),
  maintenance: (params) => api.get('/reports/maintenance', { params }).then((r) => r.data),
  technicians: () => api.get('/reports/technicians').then((r) => r.data),
  preventive: () => api.get('/reports/preventive').then((r) => r.data),
  downtime: (params) => api.get('/reports/downtime', { params }).then((r) => r.data),
  history: (params) => api.get('/reports/history', { params }).then((r) => r.data),
};

export const notificationService = {
  list: (unreadOnly = false) =>
    api.get('/notifications', { params: { unreadOnly } }).then((r) => r.data),
  unreadCount: () => api.get('/notifications/unread-count').then((r) => r.data.count),
  markRead: (id) => api.put(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.put('/notifications/read-all').then((r) => r.data),
};

export const userService = {
  list: (params) => api.get('/users', { params }).then((r) => r.data),
  getById: (id) => api.get(`/users/${id}`).then((r) => r.data),
  create: (payload) => api.post('/users', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/users/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/users/${id}`),
};
