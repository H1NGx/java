import { ElNotification } from 'element-plus'

const FEEDBACK_TITLES = {
  success: '操作成功',
  error: '操作失败',
  warning: '提示',
  info: '提示'
}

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
