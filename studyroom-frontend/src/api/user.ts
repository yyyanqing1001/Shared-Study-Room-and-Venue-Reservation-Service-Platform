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

export const loginApi = (data: LoginDTO) => post<UserVO>('/users/login', data)
export const registerApi = (data: RegisterDTO) => post<void>('/users/register', data)
export const getUserApi = (id: number) => get<UserVO>(`/users/${id}`)
