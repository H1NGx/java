import api from './index'

export const doctorLogin = (data) => api.post('/auth/doctor/login', data)
export const patientLogin = (data) => api.post('/auth/patient/login', data)
export const adminLogin = (data) => api.post('/auth/admin/login', data)
export const staffLogin = (data) => api.post('/auth/staff/login', data)
export const patientRegister = (data) => api.post('/auth/patient/register', data)
export const doctorRegister = (data) => api.post('/auth/doctor/register', data)
export const logout = () => api.post('/auth/logout')
export const getDepartments = () => api.get('/auth/departments')
export const getDoctors = (deptId) => api.get('/auth/doctors', { params: { departmentId: deptId } })
export const getUserInfo = () => api.get('/auth/user/info')
