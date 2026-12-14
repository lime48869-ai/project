import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * Axios 封装：baseURL 用相对路径 /api，开发走 Vite proxy，生产走 Nginx 反代
 * 直接读写 localStorage，避免与 Pinia / Router 循环依赖
 */
const service = axios.create({
  baseURL: '/api',
  timeout: 20000,
  headers: { 'Content-Type': 'application/json;charset=UTF-8' }
})

const TOKEN_KEY = 'order_token'
const USER_KEY = 'order_user'

function redirectLogin() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  if (!window.location.pathname.startsWith('/login')) {
    const redirect = encodeURIComponent(window.location.pathname + window.location.search)
    window.location.href = `/login?redirect=${redirect}`
  }
}

service.interceptors.request.use(config => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

service.interceptors.response.use(
  response => {
    const res = response.data
    if (res && res.code === 200) return res.data
    const message = (res && res.message) || '请求失败'
    if (res && res.code === 401) {
      ElMessage.error(message)
      redirectLogin()
      return Promise.reject(new Error(message))
    }
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
  error => {
    const status = error.response && error.response.status
    const body = error.response && error.response.data
    let message = (body && body.message) || error.message || '网络异常'
    if (status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      redirectLogin()
      return Promise.reject(error)
    }
    if (status === 403) message = (body && body.message) || '无权限访问'
    if (status === 404) message = (body && body.message) || '接口不存在'
    if (error.code === 'ECONNABORTED') message = '请求超时，请稍后重试'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default service
