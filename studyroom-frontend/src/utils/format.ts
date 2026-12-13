import dayjs from 'dayjs'

/** 时间/金额格式化工具 */

export function formatDate(value?: string): string {
  if (!value) return '-'
  return value.slice(0, 10)
}

export function formatTime(value?: string): string {
  if (!value) return '-'
  const raw = value.length >= 16 && value.includes('T') ? value.slice(11, 16) : value
  return raw.length >= 5 ? raw.slice(0, 5) : raw
}

export function formatDateTime(value?: string): string {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

export function formatMoney(value?: number | string | null): string {
  const num = Number(value ?? 0)
  return `¥${num.toFixed(2)}`
}

/** 由日期 + 时间拼出后端 LocalDateTime 所需的 ISO 字符串 */
export function toDateTime(date: string, time: string): string {
  return `${date}T${time.length === 5 ? `${time}:00` : time}`
}

export function today(): string {
  return dayjs().format('YYYY-MM-DD')
}

export function shiftDate(date: string, days: number): string {
  return dayjs(date).add(days, 'day').format('YYYY-MM-DD')
}

/** 预约状态 → 文案与标签色 */
export function reservationStatusText(status?: string): { text: string; type: 'success' | 'warning' | 'info' | 'danger' } {
  switch (status) {
    case 'PENDING_PAY':
      return { text: '待支付', type: 'warning' }
    case 'PAID':
      return { text: '已支付', type: 'success' }
    case 'CHECKED_IN':
      return { text: '已签到', type: 'success' }
    case 'COMPLETED':
      return { text: '已完成', type: 'info' }
    case 'CANCELLED':
      return { text: '已取消', type: 'info' }
    case 'EXPIRED':
      return { text: '已过期', type: 'danger' }
    default:
      return { text: status || '-', type: 'info' }
  }
}

export function durationText(minutes?: number | null): string {
  const value = Number(minutes ?? 0)
  if (value <= 0) return '0 分钟'
  const hour = Math.floor(value / 60)
  const min = value % 60
  if (hour && min) return `${hour} 小时 ${min} 分钟`
  if (hour) return `${hour} 小时`
  return `${min} 分钟`
}
