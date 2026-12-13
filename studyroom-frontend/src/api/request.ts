import axios from 'axios'

/** 后端统一返回结构，对应 com.campus.studyroom.common.Result */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

/** 带 Token 的 Axios 实例，baseURL /api 由 Vite 代理到后端 8080 */
const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const result = response.data as ApiResult<unknown>
    if (result && typeof result.code === 'number' && result.code !== 200) {
      if (result.code === 401) {
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        window.location.href = '/login'
      }
      return Promise.reject(new Error(result.message || '请求失败'))
    }
    return response
  },
  (error) => Promise.reject(error)
)

async function unwrap<T>(promise: Promise<{ data: ApiResult<T> }>): Promise<T> {
  const response = await promise
  return response.data.data
}

export function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return unwrap(request.get<ApiResult<T>>(url, { params }))
}

export function post<T>(url: string, data?: unknown): Promise<T> {
  return unwrap(request.post<ApiResult<T>>(url, data))
}

export function del<T>(url: string): Promise<T> {
  return unwrap(request.delete<ApiResult<T>>(url))
}

export default request
