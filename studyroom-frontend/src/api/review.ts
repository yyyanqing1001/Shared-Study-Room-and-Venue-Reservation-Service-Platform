
import { del, get, post } from './request'
import type { PageVO } from './checkin'

export interface ReviewDTO {
  reservationId: number
  venueId?: number
  rating: number
  content?: string
  images?: string
  anonymous?: boolean
}

export interface ReviewVO {
  id: number
  userId: number
  venueId: number
  reservationId: number
  username?: string
  displayName?: string
  realName?: string
  venueName?: string
  rating: number
  content?: string
  images?: string
  anonymous?: boolean
  reply?: string
  replyTime?: string
  createTime?: string
}

export interface ReviewSummary {
  venueId: number
  averageRating: number
  reviewCount: number
  distribution: { rating: number; count: number }[]
}

export interface ReviewableVO {
  reservationId: number
  venueId: number
  venueName: string
  reservationDate: string
  startTime: string
  endTime: string
  amount: number
}

export const submitReviewApi = (data: ReviewDTO) => post<void>('/reviews', data)
export const listReviewsApi = (venueId: number, rating?: number, pageNum = 1, pageSize = 10) =>
  get<PageVO<ReviewVO>>('/reviews', { venueId, rating, pageNum, pageSize })
export const myReviewsApi = () => get<ReviewVO[]>('/reviews/mine')
export const reviewableApi = () => get<ReviewableVO[]>('/reviews/reviewable')
export const reviewSummaryApi = (venueId: number) => get<ReviewSummary>('/reviews/summary', { venueId })
export const replyReviewApi = (id: number, reply: string) => post<void>(`/reviews/${id}/reply`, { reply })
export const deleteReviewApi = (id: number) => del<void>(`/reviews/${id}`)
