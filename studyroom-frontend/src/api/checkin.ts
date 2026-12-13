/**
 * 归属：D 同学 · 扫码签到与违规申诉
 * 后端接口：POST /checkin/token · POST /checkin · POST /checkin/checkout · GET /checkin/violations · POST /checkin/scan
 *
 * 维护约定：页面组件只从这里 import 函数，不直接写 URL。
 * 后端改路径 / 改字段时，只改本文件即可，界面无需调整。
 */
import { get, post } from './request'

export interface PageVO<T> {
  total: number
  pageNum: number
  pageSize: number
  list: T[]
}

export interface CheckinDTO {
  token: string
  source?: 'QR' | 'MANUAL' | 'CHECKER'
}

export interface CheckoutDTO {
  token?: string
  reservationId?: number
}

export interface CheckinVO {
  reservationId: number
  userId: number
  reservationNo?: string
  venueName?: string
  reservationDate?: string
  startTime?: string
  endTime?: string
  checkinTime?: string
  checkoutTime?: string
  stayMinutes?: number
  late?: boolean
  lateMinutes?: number
  overstayMinutes?: number
  action?: 'CHECK_IN' | 'CHECK_OUT'
  status?: string
  success: boolean
  message: string
}

/** 一次性签到二维码（二维码内容就是 token，不含预约 ID） */
export interface CheckinQrVO {
  reservationId: number
  reservationNo: string
  venueName: string
  reservationDate: string
  startTime: string
  endTime: string
  token: string
  qrContent: string
  qrImage: string
  expireTime: string
  createTime: string
}

export type ViolationType = 'NO_SHOW' | 'OVERTIME' | 'LATE' | 'ABUSE'

export interface ViolationVO {
  id: number
  userId: number
  reservationId?: number
  type: ViolationType
  typeDesc: string
  reason?: string
  penalty?: string
  status: 'EFFECTIVE' | 'REVOKED'
  appealStatus: 'NONE' | 'PENDING' | 'APPROVED' | 'REJECTED'
  appealStatusDesc?: string
  appealReason?: string
  appealTime?: string
  appealHandleRemark?: string
  appealHandleTime?: string
  occurTime?: string
  createTime?: string
  reservationNo?: string
  venueName?: string
  username?: string
}

export interface ViolationQuery {
  type?: string
  status?: string
  appealStatus?: string
  userId?: number
  mine?: boolean
  pageNum?: number
  pageSize?: number
}

// ---------------- 签到（D同学）
export const generateTokenApi = (reservationId: number) =>
  post<CheckinQrVO>('/checkin/token', { reservationId })
export const checkinApi = (data: CheckinDTO) => post<CheckinVO>('/checkin', data)
export const checkoutApi = (data: CheckoutDTO) => post<CheckinVO>('/checkin/checkout', data)
export const myCheckinRecordsApi = () => get<CheckinVO[]>('/checkin/records')

// ---------------- 违规与申诉（D同学）
export const listViolationsApi = (params: ViolationQuery) =>
  get<PageVO<ViolationVO>>('/checkin/violations', params as Record<string, unknown>)
export const appealApi = (id: number, reason: string) =>
  post<void>(`/checkin/violations/${id}/appeal`, { reason })
export const handleAppealApi = (id: number, approved: boolean, remark?: string) =>
  post<void>(`/checkin/violations/${id}/handle`, { approved, remark })
export const recordViolationApi = (data: { userId?: number; reservationId?: number; type: string; reason?: string; penalty?: string }) =>
  post<void>('/checkin/violation', data)
export const scanViolationsApi = () => post<number>('/checkin/scan')
