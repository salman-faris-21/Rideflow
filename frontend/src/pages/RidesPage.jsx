import { useCallback, useEffect, useState } from 'react'
import { useOutletContext } from 'react-router-dom'
import EmptyState from '../components/EmptyState'
import ErrorState from '../components/ErrorState'
import LoadingBlock from '../components/LoadingBlock'
import RideSummary from '../components/RideSummary'
import { getActiveRide, getRidesByRider } from '../services/rideApi'
import { getErrorMessage, isNoActiveRide } from '../utils/errors'
import { isUuid } from '../utils/format'

export default function RidesPage() {
  const { riderId } = useOutletContext()
  const [rides, setRides] = useState([])
  const [activeRide, setActiveRide] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    if (!isUuid(riderId)) {
      setLoading(false)
      setError('Enter a valid rider id to load rides.')
      setRides([])
      setActiveRide(null)
      return
    }

    setLoading(true)
    setError('')
    let listFailed = false
    try {
      const list = await getRidesByRider(riderId.trim())
      setRides(Array.isArray(list) ? list : [])
    } catch (err) {
      listFailed = true
      setRides([])
      setError(getErrorMessage(err))
    }

    try {
      const active = await getActiveRide(riderId.trim())
      setActiveRide(active)
    } catch (err) {
      setActiveRide(null)
      if (!listFailed && !isNoActiveRide(err)) {
        setError(getErrorMessage(err))
      }
    } finally {
      setLoading(false)
    }
  }, [riderId])

  useEffect(() => {
    load()
  }, [load])

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="font-display text-4xl font-semibold">My rides</h1>
          <p className="mt-2 text-mute">Loaded from the ride service for this rider id.</p>
        </div>
        <button type="button" onClick={load} className="rounded-full border border-line px-4 py-2 text-sm font-semibold">
          Refresh
        </button>
      </div>

      {loading && <LoadingBlock lines={3} />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}

      {!loading && !error && activeRide && (
        <section className="space-y-3">
          <h2 className="font-semibold">Active ride</h2>
          <RideSummary ride={activeRide} to={`/rides/${activeRide.id}`} />
        </section>
      )}

      {!loading && !error && rides.length === 0 && (
        <EmptyState title="No rides yet" detail="Request a ride and it will show up here." />
      )}

      {!loading && !error && rides.length > 0 && (
        <section className="space-y-3">
          <h2 className="font-semibold">History</h2>
          <div className="grid gap-3">
            {rides.map((ride) => (
              <RideSummary key={ride.id} ride={ride} to={`/rides/${ride.id}`} />
            ))}
          </div>
        </section>
      )}
    </div>
  )
}
