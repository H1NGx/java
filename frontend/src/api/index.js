import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true
})

api.interceptors.response.use(
  res => res.data,
  err => {
    const msg = err.response?.data?.message || '服务器错误'
    return { success: false, message: msg }
  }
)

export default api
