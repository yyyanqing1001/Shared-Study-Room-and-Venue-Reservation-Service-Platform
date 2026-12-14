/**
 * 归属：B 同学 · 场地与排期
 * 后端接口：GET /venues · GET /venues/{id} · GET /venues/{id}/calendar · GET /venues/price
 *
 * 维护约定：页面组件只从这里 import 函数，不直接写 URL。
 * 后端改路径 / 改字段时，只改本文件即可，界面无需调整。
 */
import { get } from './request'

export interface VenueQuery {
  keyword?: string
  type?: string
  minCapacity?: number
  maxCapacity?: number
  date?: string
  startTime?: string
  endTime?: string
  pageNum?: number
  pageSize?: number
}

export interface Venue {
  id: number
  name: string
  type: string
  location: string
  capacity: number
  basePrice: number
  description: string
  /** 后端 venues.status 是 varchar：AVAILABLE / DISABLED */
  status: string | number
  openTime: string
  closeTime: string
}

/** 状态是否开放，兼容旧数字（1）与真实字符串（AVAILABLE） */
export function isVenueOpen(status?: string | number | null): boolean {
  if (status == null) return true
  if (typeof status === 'number') return status === 1
  return status !== 'DISABLED' && status !== 'CLOSED'
}

export interface TimeSlot {
  startTime: string
  endTime: string
  available: boolean
  price: number
}

export interface CalendarVO {
  date: string
  venueId: number
  slots: TimeSlot[]
}

export const getVenuesApi = (params: VenueQuery) => get<Venue[] | { list?: Venue[]; records?: Venue[] }>('/venues', params as Record<string, unknown>)
export const getVenueApi = (id: number) => get<Venue>(`/venues/${id}`)
export const getCalendarApi = (id: number, date: string) => get<CalendarVO>(`/venues/${id}/calendar`, { date })
export const calculatePriceApi = (venueId: number, start: string, end: string) =>
  get<number>('/prices/calculate', { venueId, start, end })

/** 场地列表接口可能返回数组，也可能返回分页对象，统一摊平成数组 */
export function toVenueArray(payload: Venue[] | { list?: Venue[]; records?: Venue[] } | null | undefined): Venue[] {
  if (!payload) return []
  if (Array.isArray(payload)) return payload
  return payload.list || payload.records || []
}
