/** 时间/金额格式化工具 */

export function formatDate(value?: string): string {
  if (!value) return '-'
  return value.slice(0, 10)
}

export function formatTime(value?: string): string {
  if (!value) return '-'
  return value.length >= 16 ? value.slice(11, 16) : value
}

export function formatDateTime(value?: string): string {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

export function formatMoney(value?: number): string {
  return `¥${(value ?? 0).toFixed(2)}`
}

/** 由日期 + 时间拼出后端 LocalDateTime 所需的 ISO 字符串 */
export function toDateTime(date: string, time: string): string {
  return `${date}T${time.length === 5 ? `${time}:00` : time}`
}
