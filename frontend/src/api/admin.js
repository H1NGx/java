import api from './index'

export const getAdminSummary = () => api.get('/admin/summary')
export const listAdminResource = (resource) => api.get(`/admin/${resource}`)
export const createAdminResource = (resource, data) => api.post(`/admin/${resource}`, data)
export const updateAdminResource = (resource, id, data) => api.put(`/admin/${resource}/${id}`, data)
export const deleteAdminResource = (resource, id) => api.delete(`/admin/${resource}/${id}`)
