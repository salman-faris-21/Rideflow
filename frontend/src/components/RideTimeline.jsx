import { RIDE_FLOW } from '../utils/format'

export default function RideTimeline({ status }) {
  const activeIndex = RIDE_FLOW.indexOf(status)
  const offPath = status === 'CANCELLED' || status === 'FAILED'

  return (
    <ol className="space-y-3">
      {RIDE_FLOW.map((step, index) => {
        const reached = !offPath && activeIndex >= index
        const current = status === step
        return (
          <li key={step} className="flex items-center gap-3">
            <span
              className={`h-2.5 w-2.5 rounded-full ${
                current ? 'bg-pine ring-4 ring-pine/20' : reached ? 'bg-pine' : 'bg-line'
              }`}
            />
            <span className={reached || current ? 'font-semibold text-ink' : 'text-mute'}>
              {step.replaceAll('_', ' ')}
            </span>
          </li>
        )
      })}
      {offPath && (
        <li className="flex items-center gap-3">
          <span className="h-2.5 w-2.5 rounded-full bg-red-700" />
          <span className="font-semibold text-ink">{status.replaceAll('_', ' ')}</span>
        </li>
      )}
    </ol>
  )
}
