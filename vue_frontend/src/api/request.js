import axios from 'axios'

/**
 * axios 实例
 * - baseURL 为空，通过 Vite 代理转发
 * - withCredentials 确保 Session Cookie 被发送
 */
const request = axios.create({
  timeout: 10000,
  withCredentials: true,
})

// 响应拦截器：401 未登录时跳转到登录页
request.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      // 不在登录页时才跳转
      if (!window.location.hash.includes('/login')) {
        window.location.hash = '#/login'
      }
    }
    return Promise.reject(error)
  }
)

export default request
