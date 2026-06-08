/**
 * api/auth.js — 认证与注册相关 API
 *
 * 本模块封装所有与身份认证、注册、科室/医生查询相关的后端接口。
 * 所有函数均返回 Promise，resolve 值统一为 { success, data, message } 结构。
 *
 * 涉及的接口前缀：/api/auth/*
 * 涵盖角色：患者 (patient)、医生 (doctor)、管理员 (admin)、护士/职员 (staff)
 */

import api from './index'

/**
 * 医生登录
 * POST /api/auth/doctor/login
 * @param {Object} data - 登录凭证，包含医生编号、密码等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const doctorLogin = (data) => api.post('/auth/doctor/login', data)

/**
 * 患者登录
 * POST /api/auth/patient/login
 * @param {Object} data - 登录凭证，包含身份证号、密码等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const patientLogin = (data) => api.post('/auth/patient/login', data)

/**
 * 管理员登录
 * POST /api/auth/admin/login
 * @param {Object} data - 登录凭证，包含管理员账号、密码等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const adminLogin = (data) => api.post('/auth/admin/login', data)

/**
 * 护士/职员登录
 * POST /api/auth/staff/login
 * @param {Object} data - 登录凭证，包含职工编号、密码等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const staffLogin = (data) => api.post('/auth/staff/login', data)

/**
 * 患者注册
 * POST /api/auth/patient/register
 * @param {Object} data - 注册信息，包含姓名、身份证号、密码、性别、出生日期等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const patientRegister = (data) => api.post('/auth/patient/register', data)

/**
 * 医生注册
 * POST /api/auth/doctor/register
 * @param {Object} data - 注册信息，包含医生编号、姓名、密码、科室ID等字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const doctorRegister = (data) => api.post('/auth/doctor/register', data)

/**
 * 登出
 * POST /api/auth/logout
 * @returns {Promise} resolve 为 { success, data, message }
 *          后端会清除当前会话的登录态
 */
export const logout = () => api.post('/auth/logout')

/**
 * 获取全部科室列表
 * GET /api/auth/departments
 * @returns {Promise} resolve 为 { success, data (科室数组), message }
 *                    常用于注册/挂号时选择科室
 */
export const getDepartments = () => api.get('/auth/departments')

/**
 * 根据科室ID获取该科室下的医生列表
 * GET /api/auth/doctors?departmentId=xxx
 * @param {number|string} deptId - 科室ID
 * @returns {Promise} resolve 为 { success, data (医生数组), message }
 */
export const getDoctors = (deptId) => api.get('/auth/doctors', { params: { departmentId: deptId } })

/**
 * 获取当前登录用户的信息
 * GET /api/auth/user/info
 * @returns {Promise} resolve 为 { success, data (用户信息对象), message }
 *                    后端通过 session 识别当前用户并返回对应角色信息
 */
export const getUserInfo = () => api.get('/auth/user/info')
