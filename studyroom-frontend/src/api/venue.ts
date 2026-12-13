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
  status: number
  openTime: string
  closeTime: string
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

export const getVenuesApi = (params: VenueQuery) => get<Venue[]>('/venues', params as Record<string, unknown>)
export const getVenueApi = (id: number) => get<Venue>(`/venues/${id}`)
export const getCalendarApi = (id: number, date: string) => get<CalendarVO>(`/venues/${id}/calendar`, { date })
export const calculatePriceApi = (venueId: number, start: string, end: string) =>
  get<number>('/prices/calculate', { venueId, start, end })
