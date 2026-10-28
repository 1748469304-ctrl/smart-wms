import axios, { type AxiosInstance } from 'axios'
import { message } from 'ant-design-vue'
import router from '@/router'

const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('wms_token')
  if (token) {
    config.headers.Authorization = token
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    // 流式/非标准结构直接放行
    if (res == null || typeof res !== 'object' || res.code === undefined) {
      return res
    }
    if (res.code === 200) {
      return res.data
    }
    if (res.code === 401) {
      handleUnauthorized()
      return Promise.reject(new Error(res.msg || '未登录'))
    }
    message.error(res.msg || '请求失败')
    return Promise.reject(new Error(res.msg || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      handleUnauthorized()
    } else {
      message.error(error.response?.data?.msg || error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

function handleUnauthorized() {
  message.warning('登录已过期，请重新登录')
  localStorage.removeItem('wms_token')
  localStorage.removeItem('wms_user')
  if (router.currentRoute.value.path !== '/login') {
    router.replace('/login')
  }
}

export default request
