import { statusLabel } from '../utils/format'

const TONES = {
  REQUESTED: 'bg-stone-100 text-stone-700',
  MATCHING: 'bg-amber-100 text-amber-800',
  DRIVER_ASSIGNED: 'bg-sky-100 text-sky-800',
  ACCEPTED: 'bg-teal-100 text-teal-800',
  IN_PROGRESS: 'bg-emerald-100 text-emerald-800',
  COMPLETED: 'bg-pine/10 text-pine',
  CANCELLED: 'bg-stone-200 text-stone-600',
  FAILED: 'bg-red-100 text-red-700',
  AVAILABLE: 'bg-emerald-100 text-emerald-800',
  RESERVED: 'bg-amber-100 text-amber-800',
  BUSY: 'bg-sky-100 text-sky-800',
  OFFLINE: 'bg-stone-200 text-stone-600',
  SEARCHING: 'bg-amber-100 text-amber-800',
  ASSIGNED: 'bg-sky-100 text-sky-800',
  PENDING: 'bg-stone-100 text-stone-700',
}

export default function StatusBadge({ status }) {
  const tone = TONES[status] || 'bg-stone-100 text-stone-700'
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold tracking-wide ${tone}`}>
      {statusLabel(status)}
    </span>
  )
}
