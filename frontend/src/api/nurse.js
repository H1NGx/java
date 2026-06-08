/**
 * api/nurse.js — 护士端 API
 *
 * 本模块封装护士工作台所有业务接口，涵盖：
 * - 签到管理（当日签到列表、开始就诊）
 * - 药品订单管理（列表、详情、确认取药）
 * - 住院患者管理（列表查询）
 * - 护理记录（按入院和日期查询、创建）
 * - 个人资料（查看、修改、注销）
 *
 * 所有接口前缀：/api/nurse/*
 */

import api from './index'

/**
 * 获取当日的签到/报到列表
 * GET /api/nurse/check-ins/today?date=yyyy-MM-dd
 * @param {string} date - 日期字符串，格式 yyyy-MM-dd
 * @returns {Promise} resolve 为 { success, data (签到记录数组), message }
 *                    用于护士查看当天已签到的候诊患者
 */
export const getTodayCheckIns = (date) => api.get('/nurse/check-ins/today', { params: { date } })

/**
 * 开始就诊（叫号）
 * PUT /api/nurse/check-ins/:appointmentId/start
 * @param {number|string} appointmentId - 预约记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 *                    将签到状态改为就诊中，通知医生端该患者已就位
 */
export const startConsultation = (appointmentId) => api.put(`/nurse/check-ins/${appointmentId}/start`)

/**
 * 查询护士相关的药品订单列表
 * GET /api/nurse/drug-orders
 * @param {Object} [params={}] - 可选查询参数，如 page、size、status、patientName 等
 * @returns {Promise} resolve 为 { success, data (分页订单数据), message }
 */
export const getNurseDrugOrders = (params = {}) => api.get('/nurse/drug-orders', { params })

/**
 * 查看药品订单详情
 * GET /api/nurse/drug-orders/:orderId
 * @param {number|string} orderId - 订单ID
 * @returns {Promise} resolve 为 { success, data (订单详情对象), message }
 */
export const getNurseDrugOrderDetail = (orderId) => api.get(`/nurse/drug-orders/${orderId}`)

/**
 * 护士确认取药（代为确认或协助取药流程）
 * PUT /api/nurse/drug-orders/:orderId/pickup
 * @param {number|string} orderId - 订单ID
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const confirmNursePickup = (orderId) => api.put(`/nurse/drug-orders/${orderId}/pickup`)

/**
 * 获取住院患者列表
 * GET /api/nurse/inpatients
 * @param {Object} [params={}] - 可选查询参数，如 wardId、search 等
 * @returns {Promise} resolve 为 { success, data (住院患者数组), message }
 */
export const getNurseInpatients = (params = {}) => api.get('/nurse/inpatients', { params })

/**
 * 按入院记录和日期查询护理记录
 * GET /api/nurse/nursing-records?admissionId=xxx&date=yyyy-MM-dd
 * @param {number|string} admissionId - 入院记录ID
 * @param {string} date - 日期字符串，格式 yyyy-MM-dd
 * @returns {Promise} resolve 为 { success, data (护理记录数组), message }
 */
export const getNursingRecords = (admissionId, date) => api.get('/nurse/nursing-records', { params: { admissionId, date } })

/**
 * 创建新的护理记录
 * POST /api/nurse/nursing-records
 * @param {Object} data - 护理记录内容，包含 admissionId、date、体温、血压、护理措施等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const createNursingRecord = (data) => api.post('/nurse/nursing-records', data)

/**
 * 获取护士个人资料
 * GET /api/nurse/profile
 * @returns {Promise} resolve 为 { success, data (护士信息对象), message }
 */
export const getNurseProfile = () => api.get('/nurse/profile')

/**
 * 更新护士个人资料
 * PUT /api/nurse/profile
 * @param {Object} data - 要更新的字段，如电话、所属科室等
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const updateNurseProfile = (data) => api.put('/nurse/profile', data)

/**
 * 注销护士账号
 * DELETE /api/nurse/profile
 * @param {Object} data - 注销确认信息（通常包含密码验证）
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const deleteNurseProfile = (data) => api.delete('/nurse/profile', { data })
