import api from './index'

export const getTodayCheckIns = () => api.get('/nurse/check-ins/today')
export const checkInAppointment = (appointmentId) => api.post(`/nurse/check-ins/${appointmentId}`)
export const startConsultation = (appointmentId) => api.put(`/nurse/check-ins/${appointmentId}/start`)
export const getNurseDrugOrders = (params = {}) => api.get('/nurse/drug-orders', { params })
export const getNurseDrugOrderDetail = (orderId) => api.get(`/nurse/drug-orders/${orderId}`)
export const confirmNursePickup = (orderId) => api.put(`/nurse/drug-orders/${orderId}/pickup`)
export const getNurseInpatients = () => api.get('/nurse/inpatients')
export const getNursingRecords = (admissionId) => api.get('/nurse/nursing-records', { params: { admissionId } })
export const createNursingRecord = (data) => api.post('/nurse/nursing-records', data)
