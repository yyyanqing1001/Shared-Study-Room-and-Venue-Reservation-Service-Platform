import { get, post } from './request'

export interface CheckinDTO {
  token: string
}

export interface CheckinVO {
  reservationId: number
  userId: number
  checkinTime: string
  success: boolean
  message: string
}

export interface ViolationDTO {
  userId: number
  reservationId: number
  type: string
  reason: string
  penalty?: string
}

export interface ReviewDTO {
  venueId: number
  reservationId?: number
  rating: number
  content?: string
  images?: string
}

export interface StatsVO {
  totalUsers: number
  totalReservations: number
  totalOrders: number
  totalRevenue: number
  averageRating: number
  violationCount: number
}

// 签到（D同学）
export const generateTokenApi = (reservationId: number) => post<string>('/checkin/token', { reservationId })
export const checkinApi = (data: CheckinDTO) => post<CheckinVO>('/checkin', data)
export const recordViolationApi = (data: ViolationDTO) => post<void>('/checkin/violation', data)

// 评价与统计（D同学）
export const submitReviewApi = (data: ReviewDTO) => post<void>('/reviews', data)
export const getReviewsApi = (venueId: number) => get<unknown[]>('/reviews', { venueId })
export const getStatsApi = () => get<StatsVO>('/stats/overview')
