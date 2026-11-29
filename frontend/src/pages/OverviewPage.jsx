import { useCallback, useEffect, useMemo, useState } from 'react'
import { useOutletContext } from 'react-router-dom'
import EmptyState from '../components/EmptyState'
import ErrorState from '../components/ErrorState'
import LoadingBlock from '../components/LoadingBlock'
import RideSummary from '../components/RideSummary'
import StatusBadge from '../components/StatusBadge'
import { findNearbyDrivers, getAvailableDrivers, registerDriver } from '../services/driverApi'
import { getRidesByRider } from '../services/rideApi'
import { getErrorMessage } from '../utils/errors'
import { ACTIVE_RIDE_STATUSES, formatCoordinate, isUuid, shortId } from '../utils/format'

export default function OverviewPage() {
  const { riderId } = useOutletContext()
  const [rides, setRides] = useState([])
  const [drivers, setDrivers] = useState([])
  const [rideError, setRideError] = useState('')
  const [driverError, setDriverError] = useState('')
  const [loading, setLoading] = useState(true)
  const [name, setName] = useState('')
  const [phone, setPhone] = useState('')
  const [registering, setRegistering] = useState(false)
  const [registered, setRegistered] = useState(null)
  const [registerError, setRegisterError] = useState('')
  const [nearby, setNearby] = useState(null)
  const [nearbyError, setNearbyError] = useState('')
  const [searching, setSearching] = useState(false)
  const [longitude, setLongitude] = useState('77.5946')
  const [latitude, setLatitude] = useState('12.9716')
  const [radiusKm, setRadiusKm] = useState('5')

  const load = useCallback(async () => {
    setLoading(true)
    setRideError('')
    setDriverError('')

    if (!isUuid(riderId)) {
      setRides([])
      setRideError('Enter a valid rider id to load rides.')
    } else {
      try {
        const list = await getRidesByRider(riderId.trim())
        setRides(Array.isArray(list) ? list : [])
      } catch (err) {
        setRides([])
        setRideError(getErrorMessage(err))
      }
    }

    try {
      const list = await getAvailableDrivers()
      setDrivers(Array.isArray(list) ? list : [])
    } catch (err) {
      setDrivers([])
      setDriverError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [riderId])

  useEffect(() => {
    load()
  }, [load])

  const counts = useMemo(() => {
    const byStatus = {}
    for (const ride of rides) {
      const key = ride.status || 'UNKNOWN'
      byStatus[key] = (byStatus[key] || 0) + 1
    }
    return {
      total: rides.length,
      active: rides.filter((ride) => ACTIVE_RIDE_STATUSES.has(ride.status)).length,
      byStatus,
    }
  }, [rides])

  async function onRegister(event) {
    event.preventDefault()
    if (registering) return
    setRegistering(true)
    setRegisterError('')
    setRegistered(null)
    try {
      const driver = await registerDriver({ name: name.trim(), phone: phone.trim() })
      setRegistered(driver)
      await load()
    } catch (err) {
      setRegisterError(getErrorMessage(err))
    } finally {
      setRegistering(false)
    }
  }

  async function onNearby(event) {
    event.preventDefault()
    if (searching) return
    const parsedLongitude = Number(longitude)
    const parsedLatitude = Number(latitude)
    const parsedRadius = Number(radiusKm)
    if (![parsedLongitude, parsedLatitude, parsedRadius].every(Number.isFinite)) {
      setNearbyError('Longitude, latitude, and radius must be numbers.')
      return
    }
    setSearching(true)
    setNearbyError('')
    try {
      const ids = await findNearbyDrivers({
        longitude: parsedLongitude,
        latitude: parsedLatitude,
        radiusKm: parsedRadius,
      })
      setNearby(Array.isArray(ids) ? ids : [])
    } catch (err) {
      setNearby(null)
      setNearbyError(getErrorMessage(err))
    } finally {
      setSearching(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="font-display text-4xl font-semibold">Overview</h1>
          <p className="mt-2 max-w-2xl text-mute">
            Counts come only from this rider&apos;s rides. There is no endpoint for every ride in the system.
          </p>
        </div>
        <button type="button" onClick={load} className="rounded-full border border-line px-4 py-2 text-sm font-semibold">
          Refresh
        </button>
      </div>

      {loading && <LoadingBlock lines={2} />}

      {!loading && (
        <section className="grid gap-3 sm:grid-cols-3">
          <article className="rounded-2xl border border-line bg-card p-4">
            <p className="text-sm text-mute">Your rides</p>
            <p className="mt-1 text-3xl font-semibold">{rideError ? '—' : counts.total}</p>
          </article>
          <article className="rounded-2xl border border-line bg-card p-4">
            <p className="text-sm text-mute">Active among them</p>
            <p className="mt-1 text-3xl font-semibold">{rideError ? '—' : counts.active}</p>
          </article>
          <article className="rounded-2xl border border-line bg-card p-4">
            <p className="text-sm text-mute">Available drivers</p>
            <p className="mt-1 text-3xl font-semibold">{driverError ? '—' : drivers.length}</p>
          </article>
        </section>
      )}

      {rideError && <ErrorState message={rideError} onRetry={load} />}
      {driverError && <ErrorState message={driverError} onRetry={load} />}

      {!loading && !rideError && (
        <section className="space-y-3">
          <h2 className="font-semibold">Statuses in your rides</h2>
          {Object.keys(counts.byStatus).length === 0 ? (
            <EmptyState title="No rides to summarize" detail="Request a ride first." />
          ) : (
            <div className="flex flex-wrap gap-2">
              {Object.entries(counts.byStatus).map(([status, count]) => (
                <span key={status} className="inline-flex items-center gap-2 rounded-full border border-line bg-card px-3 py-1">
                  <StatusBadge status={status} />
                  <span className="text-sm font-semibold">{count}</span>
                </span>
              ))}
            </div>
          )}
        </section>
      )}

      {!loading && !rideError && rides.length > 0 && (
        <section className="space-y-3">
          <h2 className="font-semibold">Recent rides</h2>
          <div className="grid gap-3">
            {rides.slice(0, 5).map((ride) => (
              <RideSummary key={ride.id} ride={ride} to={`/rides/${ride.id}`} />
            ))}
          </div>
        </section>
      )}

      <section className="grid gap-5 lg:grid-cols-2">
        <div className="space-y-3">
          <h2 className="font-semibold">Available drivers</h2>
          {!loading && !driverError && drivers.length === 0 && (
            <EmptyState title="No available drivers" detail="The driver service returned an empty list." />
          )}
          {drivers.length > 0 && (
            <div className="overflow-x-auto rounded-2xl border border-line bg-card">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-line text-mute">
                  <tr>
                    <th className="px-3 py-2 font-semibold">Driver</th>
                    <th className="px-3 py-2 font-semibold">Status</th>
                    <th className="px-3 py-2 font-semibold">Location</th>
                  </tr>
                </thead>
                <tbody>
                  {drivers.map((driver) => (
                    <tr key={driver.id} className="border-b border-line last:border-0">
                      <td className="px-3 py-3">
                        <p className="font-semibold">{driver.name || 'Unnamed'}</p>
                        <p className="font-mono text-xs text-mute">{shortId(driver.id)} · {driver.phone || 'No phone'}</p>
                      </td>
                      <td className="px-3 py-3"><StatusBadge status={driver.status} /></td>
                      <td className="px-3 py-3">
                        {formatCoordinate(driver.latitude)}, {formatCoordinate(driver.longitude)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="space-y-5">
          <form onSubmit={onRegister} className="space-y-3 rounded-2xl border border-line bg-card p-4">
            <h2 className="font-semibold">Register a driver</h2>
            <p className="text-sm text-mute">Calls the driver service. New drivers start offline, so they will not appear in the available list.</p>
            <input className="w-full rounded-xl border border-line px-3 py-2 text-sm" placeholder="Name" value={name} onChange={(event) => setName(event.target.value)} required />
            <input className="w-full rounded-xl border border-line px-3 py-2 text-sm" placeholder="Phone" value={phone} onChange={(event) => setPhone(event.target.value)} required />
            <button type="submit" disabled={registering} className="rounded-full bg-ink px-4 py-2 text-sm font-semibold text-white disabled:opacity-60">
              {registering ? 'Registering…' : 'Register'}
            </button>
            {registerError && <ErrorState message={registerError} onRetry={() => onRegister({ preventDefault() {} })} />}
            {registered && (
              <p className="text-sm">
                Registered <span className="font-semibold">{registered.name}</span> as <StatusBadge status={registered.status} />.
                <span className="mt-1 block font-mono text-xs text-mute">{registered.id}</span>
              </p>
            )}
          </form>

          <form onSubmit={onNearby} className="space-y-3 rounded-2xl border border-line bg-card p-4">
            <h2 className="font-semibold">Nearby drivers</h2>
            <p className="text-sm text-mute">Redis GEO search. The response is a list of driver id strings.</p>
            <div className="grid grid-cols-3 gap-2">
              <input className="rounded-xl border border-line px-3 py-2 text-sm" value={latitude} onChange={(event) => setLatitude(event.target.value)} aria-label="Latitude" />
              <input className="rounded-xl border border-line px-3 py-2 text-sm" value={longitude} onChange={(event) => setLongitude(event.target.value)} aria-label="Longitude" />
              <input className="rounded-xl border border-line px-3 py-2 text-sm" value={radiusKm} onChange={(event) => setRadiusKm(event.target.value)} aria-label="Radius in kilometers" />
            </div>
            <button type="submit" disabled={searching} className="rounded-full border border-line px-4 py-2 text-sm font-semibold disabled:opacity-60">
              {searching ? 'Searching…' : 'Search'}
            </button>
            {nearbyError && <ErrorState message={nearbyError} />}
            {nearby && nearby.length === 0 && <EmptyState title="No drivers in range" />}
            {nearby && nearby.length > 0 && (
              <ul className="space-y-1 font-mono text-xs">
                {nearby.map((id) => (
                  <li key={id}>{id}</li>
                ))}
              </ul>
            )}
          </form>
        </div>
      </section>
    </div>
  )
}
