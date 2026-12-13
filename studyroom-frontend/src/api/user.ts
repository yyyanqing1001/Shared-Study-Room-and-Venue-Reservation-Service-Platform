/**
 * 归属：A 同学 · 用户与鉴权
 * 后端接口：POST /users/login · POST /users/register · GET /users/{id}
 *
 * 维护约定：页面组件只从这里 import 函数，不直接写 URL。
 * 后端改路径 / 改字段时，只改本文件即可，界面无需调整。
 */
import { get, post } from './request'

export interface LoginDTO {
  username: string
  password: string
}

export interface RegisterDTO {
  username: string
  password: string
  realName?: string
  phone?: string
}

export interface UserVO {
  id: number
  username: string
  realName: string
  phone: string
  role: 'USER' | 'OPERATOR' | 'CHECKER'
}

/** 登录返回值：A 同学接入 JWT 后会带 token；带不带都能兼容 */
export interface LoginResult extends UserVO {
  token?: string
  accessToken?: string
}

export const loginApi = (data: LoginDTO) => post<LoginResult>('/users/login', data)
export const registerApi = (data: RegisterDTO) => post<void>('/users/register', data)
export const getUserApi = (id: number) => get<UserVO>(`/users/${id}`)
