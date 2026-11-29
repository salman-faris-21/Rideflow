import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import DriverMap from '../components/DriverMap'
import ErrorState from '../components/ErrorState'
import LoadingBlock from '../components/LoadingBlock'
import RideSummary from '../components/RideSummary'
import RideTimeline from '../components/RideTimeline'
import StatusBadge from '../components/StatusBadge'
import { useRidePolling } from '../hooks/useRidePolling'
import { useRideUpdates } from '../hooks/useRideUpdates'
import { getRideTracking } from '../services/dispatchApi'
import { cancelRide } from '../services/rideApi'
import { getErrorMessage } from '../utils/errors'
import { TERMINAL_RIDE_STATUSES, isUuid, shortId } from '../utils/format'

export default function RideDetailPage() {
  const { rideId } = useParams()
  const validId = isUuid(rideId)
  const { ride, loading, error, refresh } = useRidePolling(validId ? rideId : null)
  const rideUpdates = useRideUpdates(validId ? rideId : null)
  const [actionError, setActionError] = useState('')
  const [cancelling, setCancelling] = useState(false)
  const [driverId, setDriverId] = useState(null)
  const [liveStatus, setLiveStatus] = useState(null)
  const [driverLocation, setDriverLocation] = useState(null)

  useEffect(() => {
    if (!validId) return undefined
    let ignore = false
    getRideTracking(rideId)
      .then((tracking) => {
        if (!ignore && tracking?.driverId) setDriverId(tracking.driverId)
      })
      .catch(() => {})
    return () => {
      ignore = true
    }
  }, [rideId, validId])

  useEffect(() => {
    const update = rideUpdates.update
    if (!update) return
    if (update.rideStatus) setLiveStatus(update.rideStatus)
    if (update.driverId) setDriverId(update.driverId)
    if (Number.isFinite(Number(update.latitude)) && Number.isFinite(Number(update.longitude))) {
      setDriverLocation({
        driverId: update.driverId,
        latitude: Number(update.latitude),
        longitude: Number(update.longitude),
      })
    }
  }, [rideUpdates.update])

  async function onCancel() {
    if (!ride || cancelling) return
    setCancelling(true)
    setActionError('')
    try {
      await cancelRide(ride.id)
      await refresh()
    } catch (err) {
      setActionError(getErrorMessage(err))
    } finally {
      setCancelling(false)
    }
  }

  if (!validId) {
    return <ErrorState message="This ride id is not a valid UUID." />
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <Link to="/rides" className="text-sm font-semibold text-pine">Back to my rides</Link>
          <h1 className="mt-2 font-display text-4xl font-semibold">Ride status</h1>
        </div>
        {ride && <StatusBadge status={liveStatus || ride.status} />}
      </div>

      <div className="flex flex-wrap items-center gap-3">
        <span className={`rounded-full px-3 py-1 text-sm font-semibold ${rideUpdates.status === 'connected' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'}`}>
          {rideUpdates.status === 'connected' ? 'Ride updates connected' : 'Ride updates disconnected'}
        </span>
        <p className="max-w-2xl text-sm text-mute">
          This ride listens on <span className="font-mono text-xs">/topic/rides/{rideId}</span>. Status changes and the assigned driver’s location arrive there.
        </p>
      </div>
      {rideUpdates.error && <ErrorState message={rideUpdates.error} />}

      {loading && !ride && <LoadingBlock lines={4} />}
      {error && <ErrorState message={error} onRetry={refresh} />}

      {ride && (
        <div className="grid gap-5 lg:grid-cols-[minmax(0,1fr)_260px]">
          <div className="space-y-4">
            <div className="overflow-hidden rounded-3xl border border-line bg-card">
              <DriverMap
                locations={driverLocation?.driverId ? { [driverLocation.driverId]: driverLocation } : {}}
                center={[Number(ride.pickupLatitude), Number(ride.pickupLongitude)]}
              />
            </div>
            <RideSummary ride={{ ...ride, status: liveStatus || ride.status }} />
            <div className="rounded-2xl border border-line bg-card p-4 text-sm">
              <p className="font-semibold">Driver</p>
              <p className="mt-1 text-mute">
                {driverId
                  ? `Following ${shortId(driverId)}. The marker moves when a location update for this ride arrives.`
                  : 'Dispatch has not offered or assigned a driver for this ride yet.'}
              </p>
            </div>
            {actionError && <ErrorState message={actionError} onRetry={onCancel} />}
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={refresh} className="rounded-full border border-line px-4 py-2 text-sm font-semibold">
                Refresh
              </button>
              {(liveStatus || ride.status) && !TERMINAL_RIDE_STATUSES.has(liveStatus || ride.status) && (
                <button
                  type="button"
                  onClick={onCancel}
                  disabled={cancelling}
                  className="rounded-full bg-ink px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"
                >
                  {cancelling ? 'Cancelling…' : 'Cancel ride'}
                </button>
              )}
            </div>
          </div>
          <div className="rounded-3xl border border-line bg-card p-5">
            <h2 className="font-semibold">Lifecycle</h2>
            <div className="mt-4">
              <RideTimeline status={liveStatus || ride.status} />
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
