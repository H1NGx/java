import api from './index'

export const getTodayCheckIns = (date) => api.get('/nurse/check-ins/today', { params: { date } })
export const startConsultation = (appointmentId) => api.put(`/nurse/check-ins/${appointmentId}/start`)
export const getNurseDrugOrders = (params = {}) => api.get('/nurse/drug-orders', { params })
export const getNurseDrugOrderDetail = (orderId) => api.get(`/nurse/drug-orders/${orderId}`)
export const confirmNursePickup = (orderId) => api.put(`/nurse/drug-orders/${orderId}/pickup`)
export const getNurseInpatients = (params = {}) => api.get('/nurse/inpatients', { params })
export const getNursingRecords = (admissionId, date) => api.get('/nurse/nursing-records', { params: { admissionId, date } })
export const createNursingRecord = (data) => api.post('/nurse/nursing-records', data)
export const getNurseProfile = () => api.get('/nurse/profile')
export const updateNurseProfile = (data) => api.put('/nurse/profile', data)
export const deleteNurseProfile = (data) => api.delete('/nurse/profile', { data })
