const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

export const RIDE_FLOW = [
  'REQUESTED',
  'MATCHING',
  'DRIVER_ASSIGNED',
  'ACCEPTED',
  'IN_PROGRESS',
  'COMPLETED',
]

export const ACTIVE_RIDE_STATUSES = new Set([
  'REQUESTED',
  'MATCHING',
  'DRIVER_ASSIGNED',
  'ACCEPTED',
  'IN_PROGRESS',
])

export const TERMINAL_RIDE_STATUSES = new Set(['COMPLETED', 'CANCELLED', 'FAILED'])

export function isUuid(value) {
  return UUID_PATTERN.test(String(value || '').trim())
}

export function shortId(value) {
  if (!value) return '—'
  const text = String(value)
  return text.length > 8 ? text.slice(0, 8) : text
}

export function formatTimestamp(value) {
  if (value == null || value === '') return '—'

  let date
  if (Array.isArray(value)) {
    const [year, month, day, hour = 0, minute = 0, second = 0] = value
    date = new Date(year, month - 1, day, hour, minute, second)
  } else {
    date = new Date(value)
  }

  if (Number.isNaN(date.getTime())) return String(value)
  return date.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  })
}

export function formatCoordinate(value) {
  const number = Number(value)
  if (!Number.isFinite(number)) return '—'
  return number.toFixed(5)
}

export function statusLabel(status) {
  if (!status) return 'Unknown'
  return String(status).replaceAll('_', ' ')
}
