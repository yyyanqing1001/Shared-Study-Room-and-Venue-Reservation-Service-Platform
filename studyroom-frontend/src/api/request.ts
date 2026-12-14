import axios from 'axios'
import { ElMessage } from 'element-plus'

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
  // 联调兜底：A 同学的 JWT 接口未完成时，D 模块接口用 X-User-Id 识别当前用户。
  // JWT 就绪后这段可整体删除，后端会优先使用 SecurityContext 里的身份。
  const rawUser = localStorage.getItem('userInfo')
  if (rawUser) {
    try {
      const user = JSON.parse(rawUser) as { id?: number }
      if (user?.id) {
        config.headers['X-User-Id'] = String(user.id)
      }
    } catch {
      /* 忽略本地存储脏数据 */
    }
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
        if (!window.location.pathname.startsWith('/login')) {
          window.location.href = '/login'
        }
      }
      return Promise.reject(new Error(result.message || '请求失败'))
    }
    return response
  },
  (error) => {
    const status = error?.response?.status
    const body = error?.response?.data as ApiResult<unknown> | undefined
    const message = body?.message
      || (status === 401 ? '未登录或登录已过期' : status === 403 ? '没有权限' : error?.message)
      || '网络异常，请稍后重试'
    return Promise.reject(new Error(message))
  }
)

async function unwrap<T>(promise: Promise<{ data: ApiResult<T> }>): Promise<T> {
  const response = await promise
  return response.data.data
}

export function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return unwrap(request.get<ApiResult<T>>(url, { params }))
}

export function post<T>(url: string, data?: unknown, params?: Record<string, unknown>): Promise<T> {
  return unwrap(request.post<ApiResult<T>>(url, data, { params }))
}

export function put<T>(url: string, data?: unknown): Promise<T> {
  return unwrap(request.put<ApiResult<T>>(url, data))
}

export function del<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return unwrap(request.delete<ApiResult<T>>(url, { params }))
}

/** 统一错误提示，页面里 catch 之后调一次即可 */
const TECH_PREFIX = /^(Request failed|Network Error|timeout of|Cannot read|Unexpected token|Failed to fetch|ERR_)/i
const HAS_CN = /[\u4e00-\u9fa5]/

/**
 * 统一错误提示：后端返回的中文业务信息原样展示；
 * 纯技术性消息（HTTP 500、网络错误等）换成中文兜底，不把英文堆栈丢给用户。
 *
 * 说明：走到兜底文案说明「请求根本没到后端」或「后端返回了非业务异常」，
 * 常见原因是后端没启动、或前端代理端口与后端端口不一致（8080 被占用改 8081 时最容易遇到）。
 */
export function notifyError(error: unknown, fallback = '操作失败') {
  const raw = error instanceof Error ? error.message : ''
  const isTechnical = !raw || TECH_PREFIX.test(raw) || !HAS_CN.test(raw)
  ElMessage.error(isTechnical
    ? `${fallback}：连不上后端，请确认后端已启动，且前端代理端口与后端一致（默认 8080）`
    : raw)
}

/** 统一成功提示 */
export function notifySuccess(message = '操作成功') {
  ElMessage.success(message)
}

export default request
