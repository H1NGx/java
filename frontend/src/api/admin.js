import api from './index'

export const getAdminSummary = () => api.get('/admin/summary')
export const listAdminResource = (resource, params = {}) => api.get(`/admin/${resource}`, { params })
export const createAdminResource = (resource, data) => api.post(`/admin/${resource}`, data)
export const updateAdminResource = (resource, id, data) => api.put(`/admin/${resource}/${id}`, data)
export const deleteAdminResource = (resource, id) => api.delete(`/admin/${resource}/${id}`)
export const resetAdminAccountPassword = (resource, id, data) => api.put(`/admin/${resource}/${id}/password`, data)
export const cancelAdminAppointment = (id) => api.put(`/admin/appointments/${id}/cancel`)
