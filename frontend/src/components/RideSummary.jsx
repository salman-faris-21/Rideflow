import { Link } from 'react-router-dom'
import StatusBadge from './StatusBadge'
import { formatCoordinate, formatTimestamp, shortId } from '../utils/format'

export default function RideSummary({ ride, to }) {
  const content = (
    <article className="rounded-2xl border border-line bg-card p-4 transition hover:border-stone-400">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="font-mono text-sm text-mute">{shortId(ride.id)}</p>
          <h3 className="mt-1 font-semibold text-ink">{ride.pickupAddress || 'Pickup not labeled'}</h3>
          <p className="text-sm text-mute">to {ride.destinationAddress || 'Destination not labeled'}</p>
        </div>
        <StatusBadge status={ride.status} />
      </div>
      <dl className="mt-4 grid grid-cols-2 gap-3 text-sm">
        <div>
          <dt className="text-mute">Pickup</dt>
          <dd>{formatCoordinate(ride.pickupLatitude)}, {formatCoordinate(ride.pickupLongitude)}</dd>
        </div>
        <div>
          <dt className="text-mute">Destination</dt>
          <dd>{formatCoordinate(ride.destinationLatitude)}, {formatCoordinate(ride.destinationLongitude)}</dd>
        </div>
        <div>
          <dt className="text-mute">Requested</dt>
          <dd>{formatTimestamp(ride.requestedAt)}</dd>
        </div>
        <div>
          <dt className="text-mute">Updated</dt>
          <dd>{formatTimestamp(ride.updatedAt)}</dd>
        </div>
      </dl>
    </article>
  )

  if (!to) return content
  return (
    <Link to={to} className="block focus:outline-none focus:ring-2 focus:ring-pine rounded-2xl">
      {content}
    </Link>
  )
}
