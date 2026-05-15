import api from './index'

export const getPatientAppointments = () => api.get('/patient/appointments')
export const createAppointment = (data) => api.post('/patient/appointments', data)
export const cancelAppointment = (id) => api.put(`/patient/appointments/${id}/cancel`)
export const deleteAppointment = (id) => api.delete(`/patient/appointments/${id}`)
export const getPatientMedicalRecords = (date) => api.get('/patient/medical-records', { params: { date } })
export const getPatientMedicalRecordDetail = (id) => api.get(`/patient/medical-records/${id}`)
export const getPatientDrugOrders = (params) => api.get('/patient/drug-orders', { params })
export const getPatientDrugOrderDetail = (id) => api.get(`/patient/drug-orders/${id}`)
export const confirmPickup = (id) => api.put(`/patient/drug-orders/${id}/pickup`)
export const getPatientProfile = () => api.get('/patient/profile')
export const updatePatientProfile = (data) => api.put('/patient/profile', data)
export const deletePatientProfile = (data) => api.delete('/patient/profile', { data })
