/**
 * utils/feedback.js — 用户反馈通知工具
 *
 * 本模块对 Element Plus 的 ElNotification 进行二次封装，提供统一的消息通知入口。
 * 整个应用中的操作成功/失败/警告提示均通过此模块的 showFeedback 函数发出，
 * 确保通知样式、位置、时长保持一致。
 *
 * 依赖：element-plus 的 ElNotification 组件
 */

import { ElNotification } from 'element-plus'

/**
 * 通知类型与中文标题的映射表
 * - success: 操作成功（绿色通知）
 * - error:   操作失败（红色通知，停留时间更长）
 * - warning: 警告提示（黄色通知）
 * - info:    一般提示（蓝色通知）
 */
const FEEDBACK_TITLES = {
  success: '操作成功',
  error: '操作失败',
  warning: '提示',
  info: '提示'
}

/**
 * 统一展示通知消息
 *
 * @param {string} type    - 通知类型，可选值：'success' | 'error' | 'warning' | 'info'
 * @param {string} message - 通知正文内容（必填）
 * @param {string} [title]  - 通知标题（可选，不传则根据 type 从 FEEDBACK_TITLES 自动匹配）
 *
 * 行为细节：
 * - 错误类型通知停留 4500ms，其他类型停留 3200ms
 * - 通知显示在页面右上角 (top-right)
 * - 每条通知右上角有关闭按钮 (showClose: true)
 *
 * 使用示例：
 *   import { showFeedback } from '@/utils/feedback'
 *   showFeedback('success', '保存成功')
 *   showFeedback('error', '网络请求失败，请稍后重试')
 *   showFeedback('warning', '请先选择科室', '科室选择提示')
 */
export const showFeedback = (type, message, title) => {
  ElNotification({
    title: title || FEEDBACK_TITLES[type] || '提示',
    message,
    type,
    showClose: true,
    duration: type === 'error' ? 4500 : 3200,
    position: 'top-right'
  })
}
