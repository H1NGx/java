/**
 * api/doctor.js — 医生端 API
 *
 * 本模块封装医生工作台所有业务接口，涵盖：
 * - 住院患者管理（查看、出院）
 * - 门诊预约（按日期查询、完成就诊）
 * - 处方管理（开具、列表、详情）
 * - 药品订单管理（创建、列表、详情、取消）
 * - 个人资料（查看、修改、注销）
 * - 辅助资源（病房、药品、药房）
 *
 * 所有接口前缀：/api/doctor/*
 */

import api from './index'

/**
 * 获取医生负责的住院患者列表
 * GET /api/doctor/inpatients
 * @returns {Promise} resolve 为 { success, data (住院患者数组), message }
 */
export const getInpatients = () => api.get('/doctor/inpatients')

/**
 * 为患者办理出院
 * PUT /api/doctor/discharge
 * @param {Object} data - 出院信息，包含 admissionId (入院记录ID) 等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const discharge = (data) => api.put('/doctor/discharge', data)

/**
 * 按日期获取医生的门诊预约列表
 * GET /api/doctor/appointments?date=yyyy-MM-dd
 * @param {string} date - 日期字符串，格式 yyyy-MM-dd
 * @returns {Promise} resolve 为 { success, data (预约数组), message }
 */
export const getDoctorAppointments = (date) => api.get('/doctor/appointments', { params: { date } })

/**
 * 标记某条预约就诊已完成
 * PUT /api/doctor/appointments/:appointmentId/complete
 * @param {number|string} appointmentId - 预约记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const completeConsultation = (appointmentId) => api.put(`/doctor/appointments/${appointmentId}/complete`)

/**
 * 提交（开具）处方
 * POST /api/doctor/prescriptions
 * @param {Object} data - 处方数据，包含 appointmentId、药品列表、用法用量等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const submitPrescription = (data) => api.post('/doctor/prescriptions', data)

/**
 * 分页/条件查询医生的处方列表
 * GET /api/doctor/prescriptions
 * @param {Object} [params={}] - 可选查询参数，如 page、size、patientName 等
 * @returns {Promise} resolve 为 { success, data (分页处方数据), message }
 */
export const getDoctorPrescriptions = (params = {}) => api.get('/doctor/prescriptions', { params })

/**
 * 查看处方详情
 * GET /api/doctor/prescriptions/:id
 * @param {number|string} id - 处方ID
 * @returns {Promise} resolve 为 { success, data (处方详情对象), message }
 */
export const getDoctorPrescriptionDetail = (id) => api.get(`/doctor/prescriptions/${id}`)

/**
 * 创建药品订单（处方关联的发药订单）
 * POST /api/doctor/drug-orders
 * @param {Object} data - 订单数据，包含 prescriptionId、药品ID、数量等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const createDrugOrder = (data) => api.post('/doctor/drug-orders', data)

/**
 * 查询医生的药品订单列表
 * GET /api/doctor/drug-orders
 * @param {Object} params - 可选查询参数，如 page、size、status 等
 * @returns {Promise} resolve 为 { success, data (分页订单数据), message }
 */
export const getDoctorDrugOrders = (params) => api.get('/doctor/drug-orders', { params })

/**
 * 查看药品订单详情
 * GET /api/doctor/drug-orders/:id
 * @param {number|string} id - 订单ID
 * @returns {Promise} resolve 为 { success, data (订单详情对象), message }
 */
export const getDoctorDrugOrderDetail = (id) => api.get(`/doctor/drug-orders/${id}`)

/**
 * 取消药品订单
 * PUT /api/doctor/drug-orders/:id/cancel
 * @param {number|string} id - 待取消的订单ID
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const cancelDrugOrder = (id) => api.put(`/doctor/drug-orders/${id}/cancel`)

/**
 * 获取医生个人资料
 * GET /api/doctor/profile
 * @returns {Promise} resolve 为 { success, data (医生信息对象), message }
 */
export const getDoctorProfile = () => api.get('/doctor/profile')

/**
 * 更新医生个人资料
 * PUT /api/doctor/profile
 * @param {Object} data - 要更新的字段，如姓名、电话、科室等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const updateDoctorProfile = (data) => api.put('/doctor/profile', data)

/**
 * 注销医生账号
 * DELETE /api/doctor/profile
 * @param {Object} data - 注销确认信息（通常包含密码验证）
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const deleteDoctorProfile = (data) => api.delete('/doctor/profile', { data })

/**
 * 获取可用病房列表（用于安排住院）
 * GET /api/doctor/wards
 * @returns {Promise} resolve 为 { success, data (病房数组), message }
 */
export const getAvailableWards = () => api.get('/doctor/wards')

/**
 * 获取药品目录（用于开处方时选择药品）
 * GET /api/doctor/drugs
 * @returns {Promise} resolve 为 { success, data (药品数组), message }
 */
export const getDoctorDrugs = () => api.get('/doctor/drugs')

/**
 * 获取药房列表
 * GET /api/doctor/pharmacies
 * @returns {Promise} resolve 为 { success, data (药房数组), message }
 */
export const getPharmacies = () => api.get('/doctor/pharmacies')
