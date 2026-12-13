/**
 * 归属：D 同学 · 运营统计
 * 后端接口：GET /stats/overview · GET /stats/dashboard · GET /stats/venue-usage · GET /stats/hourly-heat · GET /stats/hot-slots
 *
 * 维护约定：页面组件只从这里 import 函数，不直接写 URL。
 * 后端改路径 / 改字段时，只改本文件即可，界面无需调整。
 */
import { get } from './request'

export interface StatsVO {
  totalUsers: number
  totalReservations: number
  totalOrders: number
  totalRevenue: number
  totalVenues: number
  totalReviews: number
  averageRating: number
  totalCheckins: number
  violationCount: number
  activeViolationCount: number
  pendingAppealCount: number
}

export interface VenueUsageVO {
  venueId: number
  venueName: string
  reservationCount: number
  bookedMinutes: number
  openMinutesPerDay: number
  days: number
  utilizationRate: number
}

export interface DailyTrendVO {
  date: string
  reservationCount: number
  bookedMinutes: number
}

export interface HourlyHeatVO {
  hour: number
  label: string
  reservationCount: number
  bookedMinutes: number
}

export interface HotSlotVO {
  startTime: string
  label: string
  reservationCount: number
  bookedMinutes: number
}

export interface DashboardVO {
  from: string
  to: string
  overview: StatsVO
  venueUsage: VenueUsageVO[]
  dailyTrend: DailyTrendVO[]
  hourlyHeat: HourlyHeatVO[]
  hotSlots: HotSlotVO[]
}

export interface StatsRange {
  from?: string
  to?: string
}

export const getStatsApi = () => get<StatsVO>('/stats/overview')
export const getDashboardApi = (params: StatsRange) => get<DashboardVO>('/stats/dashboard', params as Record<string, unknown>)
export const getVenueUsageApi = (params: StatsRange) => get<VenueUsageVO[]>('/stats/venue-usage', params as Record<string, unknown>)
export const getDailyTrendApi = (params: StatsRange) => get<DailyTrendVO[]>('/stats/daily-trend', params as Record<string, unknown>)
export const getHourlyHeatApi = (params: StatsRange) => get<HourlyHeatVO[]>('/stats/hourly-heat', params as Record<string, unknown>)
export const getHotSlotsApi = (params: StatsRange & { limit?: number }) => get<HotSlotVO[]>('/stats/hot-slots', params as Record<string, unknown>)
