/**
 * api/patient.js — 患者端 API
 *
 * 本模块封装患者端所有业务接口，涵盖：
 * - 预约管理（列表、创建、取消、签到、删除）
 * - 病历查询（按日期列表、详情）
 * - 药品订单（列表、详情、确认取药）
 * - 个人资料（查看、修改、注销）
 *
 * 所有接口前缀：/api/patient/*
 */

import api from './index'

/**
 * 获取当前患者的预约列表
 * GET /api/patient/appointments
 * @returns {Promise} resolve 为 { success, data (预约数组), message }
 */
export const getPatientAppointments = () => api.get('/patient/appointments')

/**
 * 创建新的挂号预约
 * POST /api/patient/appointments
 * @param {Object} data - 预约信息，包含 departmentId、doctorId、appointmentDate 等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const createAppointment = (data) => api.post('/patient/appointments', data)

/**
 * 取消预约
 * PUT /api/patient/appointments/:id/cancel
 * @param {number|string} id - 预约记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const cancelAppointment = (id) => api.put(`/patient/appointments/${id}/cancel`)

/**
 * 预约签到（报到）
 * POST /api/patient/appointments/:id/check-in
 * @param {number|string} id - 预约记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 *                    签到后进入候诊队列等待叫号
 */
export const checkInAppointment = (id) => api.post(`/patient/appointments/${id}/check-in`)

/**
 * 删除预约记录
 * DELETE /api/patient/appointments/:id
 * @param {number|string} id - 预约记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const deleteAppointment = (id) => api.delete(`/patient/appointments/${id}`)

/**
 * 按日期查询病历列表
 * GET /api/patient/medical-records?date=yyyy-MM-dd
 * @param {string} date - 日期字符串，格式 yyyy-MM-dd
 * @returns {Promise} resolve 为 { success, data (病历数组), message }
 */
export const getPatientMedicalRecords = (date) => api.get('/patient/medical-records', { params: { date } })

/**
 * 查看病历详情
 * GET /api/patient/medical-records/:id
 * @param {number|string} id - 病历记录ID
 * @returns {Promise} resolve 为 { success, data (病历详情对象), message }
 */
export const getPatientMedicalRecordDetail = (id) => api.get(`/patient/medical-records/${id}`)

/**
 * 查询患者的药品订单列表
 * GET /api/patient/drug-orders
 * @param {Object} params - 可选查询参数，如 page、size、status 等
 * @returns {Promise} resolve 为 { success, data (分页订单数据), message }
 */
export const getPatientDrugOrders = (params) => api.get('/patient/drug-orders', { params })

/**
 * 查看药品订单详情
 * GET /api/patient/drug-orders/:id
 * @param {number|string} id - 订单ID
 * @returns {Promise} resolve 为 { success, data (订单详情对象), message }
 */
export const getPatientDrugOrderDetail = (id) => api.get(`/patient/drug-orders/${id}`)

/**
 * 确认取药
 * PUT /api/patient/drug-orders/:id/pickup
 * @param {number|string} id - 订单ID
 * @returns {Promise} resolve 为 { success, data, message }
 *                    患者到药房取药后确认，更新订单状态
 */
export const confirmPickup = (id) => api.put(`/patient/drug-orders/${id}/pickup`)

/**
 * 获取患者个人资料
 * GET /api/patient/profile
 * @returns {Promise} resolve 为 { success, data (患者信息对象), message }
 */
export const getPatientProfile = () => api.get('/patient/profile')

/**
 * 更新患者个人资料
 * PUT /api/patient/profile
 * @param {Object} data - 要更新的字段，如电话、地址等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const updatePatientProfile = (data) => api.put('/patient/profile', data)

/**
 * 注销患者账号
 * DELETE /api/patient/profile
 * @param {Object} data - 注销确认信息（通常包含密码验证）
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const deletePatientProfile = (data) => api.delete('/patient/profile', { data })
