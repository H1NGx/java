/**
 * api/admin.js — 管理员端 API
 *
 * 本模块封装管理员后台所有业务接口。管理员 API 采用统一的 RESTful 风格，
 * 通过 resource 参数动态路由到不同资源（如 users, doctors, patients, departments 等）。
 *
 * 涵盖功能：
 * - 系统概览（汇总统计数据）
 * - 资源 CRUD（列表、创建、更新、删除）—— 适用于多种管理实体
 * - 密码重置
 * - 预约取消
 *
 * 所有接口前缀：/api/admin/*
 */

import api from './index'

/**
 * 获取系统管理概览（汇总统计数据）
 * GET /api/admin/summary
 * @returns {Promise} resolve 为 { success, data (统计数据对象), message }
 *                    通常包含各角色人数、科室数、当日预约数等聚合信息
 */
export const getAdminSummary = () => api.get('/admin/summary')

/**
 * 列出指定资源（通用分页列表查询）
 * GET /api/admin/:resource
 * @param {string} resource - 资源名称，如 "users"、"doctors"、"patients"、"departments"、"drugs"
 * @param {Object} [params={}] - 可选查询参数，如 page、size、search 等
 * @returns {Promise} resolve 为 { success, data (分页列表数据), message }
 *
 * 示例：
 *   listAdminResource('doctors', { page: 1, size: 10 })
 *   => GET /api/admin/doctors?page=1&size=10
 */
export const listAdminResource = (resource, params = {}) => api.get(`/admin/${resource}`, { params })

/**
 * 创建新资源记录
 * POST /api/admin/:resource
 * @param {string} resource - 资源名称
 * @param {Object} data - 新资源的数据对象
 * @returns {Promise} resolve 为 { success, data, message }
 *
 * 示例：
 *   createAdminResource('doctors', { name: '张医生', departmentId: 3 })
 *   => POST /api/admin/doctors
 */
export const createAdminResource = (resource, data) => api.post(`/admin/${resource}`, data)

/**
 * 更新现有资源记录
 * PUT /api/admin/:resource/:id
 * @param {string} resource - 资源名称
 * @param {number|string} id - 要更新的记录ID
 * @param {Object} data - 要更新的字段
 * @returns {Promise} resolve 为 { success, data, message }
 *
 * 示例：
 *   updateAdminResource('patients', 42, { phone: '138xxxx' })
 *   => PUT /api/admin/patients/42
 */
export const updateAdminResource = (resource, id, data) => api.put(`/admin/${resource}/${id}`, data)

/**
 * 删除资源记录
 * DELETE /api/admin/:resource/:id
 * @param {string} resource - 资源名称
 * @param {number|string} id - 要删除的记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const deleteAdminResource = (resource, id) => api.delete(`/admin/${resource}/${id}`)

/**
 * 重置账户密码
 * PUT /api/admin/:resource/:id/password
 * @param {string} resource - 资源名称（通常为 "users" 或具体角色名）
 * @param {number|string} id - 用户ID
 * @param {Object} data - 密码数据，包含 newPassword 字段
 * @returns {Promise} resolve 为 { success, data, message }
 */
export const resetAdminAccountPassword = (resource, id, data) => api.put(`/admin/${resource}/${id}/password`, data)

/**
 * 管理员取消预约
 * PUT /api/admin/appointments/:id/cancel
 * @param {number|string} id - 预约记录ID
 * @returns {Promise} resolve 为 { success, data, message }
 *                    与患者自行取消不同，此接口允许管理员强制取消任意预约
 */
export const cancelAdminAppointment = (id) => api.put(`/admin/appointments/${id}/cancel`)
