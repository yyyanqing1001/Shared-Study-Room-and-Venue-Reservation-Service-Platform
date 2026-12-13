/**
 * 归属：B 同学 · 预约与订单
 * 后端接口：POST /reservations · GET /reservations/mine · DELETE /reservations/{id} · POST /orders · POST /orders/pay · GET /orders/{orderNo}
 *
 * 维护约定：页面组件只从这里 import 函数，不直接写 URL。
 * 后端改路径 / 改字段时，只改本文件即可，界面无需调整。
 */
import { del, get, post } from './request'

export interface CreateReservationDTO {
  venueId: number
  reservationDate: string
  startTime: string
  endTime: string
}

export type ReservationStatus = 'PENDING_PAY' | 'PAID' | 'CHECKED_IN' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED'

export interface ReservationVO {
  id: number
  reservationNo: string
  venueId: number
  venueName: string
  reservationDate: string
  startTime: string
  endTime: string
  status: ReservationStatus
  amount: number
}

export type OrderStatus = 'PENDING_PAY' | 'PAID' | 'REFUNDING' | 'REFUNDED' | 'CLOSED'

export interface OrderVO {
  id: number
  orderNo: string
  venueName: string
  reservationDate: string
  startTime: string
  endTime: string
  amount: number
  status: OrderStatus
  createTime: string
}

export interface PayDTO {
  orderNo: string
  payMethod?: string
}

// 预约（B同学）
export const createReservationApi = (data: CreateReservationDTO) => post<ReservationVO>('/reservations', data)
export const cancelReservationApi = (id: number) => del<void>(`/reservations/${id}`)
export const getReservationApi = (id: number) => get<ReservationVO>(`/reservations/${id}`)
export const getMyReservationsApi = () => get<ReservationVO[]>('/reservations/mine')

// 订单与支付（B同学）
// 注意：后端 OrderController.create 用的是 @RequestParam Long reservationId
export const createOrderApi = (reservationId: number) => post<OrderVO>('/orders', undefined, { reservationId })
export const payOrderApi = (data: PayDTO) => post<OrderVO>('/orders/pay', data)
export const refundOrderApi = (id: number, reason: string) => post<void>(`/orders/${id}/refund`, undefined, { reason })
export const getOrderApi = (orderNo: string) => get<OrderVO>(`/orders/${orderNo}`)
