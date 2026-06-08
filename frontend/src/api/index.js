/**
 * api/index.js — Axios 实例与统一请求配置
 *
 * 本文件负责创建并导出一个全局共用的 Axios 实例，所有其他 API 模块
 * (auth, doctor, patient, nurse, admin) 均通过导入此实例来发起 HTTP 请求。
 *
 * 功能要点：
 * 1. 统一配置 baseURL ("/api")、超时时间 (10s)、跨域凭证携带。
 * 2. 通过响应拦截器统一处理两种结果：
 *    - 成功：直接返回 res.data，调用方可省去 .data 访问层级。
 *    - 失败：统一提取错误消息并返回 { success: false, message }，
 *      避免每个调用方都需要 try-catch 解析。
 */

import axios from 'axios'

/**
 * 创建 Axios 实例
 * - baseURL: 所有请求自动拼接 "/api" 前缀，由 Vite 代理转发至后端
 * - timeout: 10 秒超时，防止请求长时间挂起
 * - withCredentials: 允许跨域携带 Cookie（session 认证依赖）
 */
const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true
})

/**
 * 响应拦截器
 *
 * 成功回调：
 *   - 返回 res.data 而非完整 response 对象，简化调用方代码
 *   - 后端统一返回 { success, data, message } 格式，此处直接透传
 *
 * 失败回调：
 *   - 尝试从 err.response.data.message 提取后端错误信息
 *   - 若无则回退为 "服务器错误"
 *   - 始终返回 { success: false, message } 结构，确保调用方可以安全解构
 *   - 注意：此处不 reject，而是 resolve 一个统一错误对象，
 *     因此调用方无需 try-catch，只需检查返回值中的 success 字段
 */
api.interceptors.response.use(
  res => res.data,
  err => {
    const msg = err.response?.data?.message || '服务器错误'
    return { success: false, message: msg }
  }
)

export default api
