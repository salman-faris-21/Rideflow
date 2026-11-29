import { useEffect, useState } from 'react'
import DriverMap from '../components/DriverMap'
import ErrorState from '../components/ErrorState'
import { useDriverLocationStream } from '../hooks/useDriverLocationStream'
import { isUuid, shortId } from '../utils/format'

export default function LiveMapPage() {
  const { status, error, locations, publishLocation } = useDriverLocationStream()
  const [driverId, setDriverId] = useState('')
  const [latitude, setLatitude] = useState('12.9716')
  const [longitude, setLongitude] = useState('77.5946')
  const [sending, setSending] = useState(false)
  const [localError, setLocalError] = useState('')

  useEffect(() => {
    if (!sending) return undefined
    const lat = Number(latitude)
    const lng = Number(longitude)
    if (!isUuid(driverId) || !Number.isFinite(lat) || !Number.isFinite(lng)) return undefined

    let step = 0
    const timer = window.setInterval(() => {
      step += 1
      try {
        publishLocation(driverId.trim(), lat + step * 0.002, lng)
        setLocalError('')
      } catch (err) {
        setLocalError(err.message)
        setSending(false)
      }
    }, 2000)

    return () => window.clearInterval(timer)
  }, [sending, driverId, latitude, longitude, publishLocation])

  function toggleGps() {
    setLocalError('')
    if (sending) {
      setSending(false)
      return
    }
    if (!isUuid(driverId)) {
      setLocalError('Enter the id of a driver that already exists in the driver service.')
      return
    }
    if (![Number(latitude), Number(longitude)].every(Number.isFinite)) {
      setLocalError('Latitude and longitude must be numbers.')
      return
    }
    try {
      publishLocation(driverId.trim(), Number(latitude), Number(longitude))
      setSending(true)
    } catch (err) {
      setLocalError(err.message)
    }
  }

  const updates = Object.values(locations)

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="font-display text-4xl font-semibold">Live map</h1>
          <p className="mt-2 max-w-2xl text-mute">
            This page is the driver GPS. Coordinates go to the driver service, which stores them in Redis and publishes them.
            A rider watches the same driver on the ride page, which only receives updates for that ride.
          </p>
        </div>
        <span className={`rounded-full px-3 py-1 text-sm font-semibold ${status === 'connected' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'}`}>
          {status === 'connected' ? 'WebSocket connected' : 'WebSocket disconnected'}
        </span>
      </div>

      {error && <ErrorState message={error} />}
      {localError && <ErrorState message={localError} />}

      <div className="overflow-hidden rounded-3xl border border-line bg-card">
        <DriverMap locations={locations} />
      </div>

      <form
        className="grid gap-3 rounded-3xl border border-line bg-card p-4 md:grid-cols-[minmax(0,1.4fr)_repeat(2,minmax(0,0.7fr))_auto]"
        onSubmit={(event) => {
          event.preventDefault()
          toggleGps()
        }}
      >
        <label className="text-sm font-semibold">
          Driver id
          <input
            value={driverId}
            onChange={(event) => setDriverId(event.target.value)}
            placeholder="Existing driver UUID"
            className="mt-1 w-full rounded-xl border border-line px-3 py-2 font-mono text-xs"
          />
        </label>
        <label className="text-sm font-semibold">
          Latitude
          <input value={latitude} onChange={(event) => setLatitude(event.target.value)} className="mt-1 w-full rounded-xl border border-line px-3 py-2 text-sm" />
        </label>
        <label className="text-sm font-semibold">
          Longitude
          <input value={longitude} onChange={(event) => setLongitude(event.target.value)} className="mt-1 w-full rounded-xl border border-line px-3 py-2 text-sm" />
        </label>
        <button
          type="submit"
          disabled={status !== 'connected'}
          className="self-end rounded-full bg-pine px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"
        >
          {sending ? 'Stop GPS' : 'Start GPS'}
        </button>
      </form>

      <p className="text-sm text-mute">
        The driver must already be registered. A missing driver is rejected by the driver service and the marker will not move.
        {updates.length > 0 && ` Last update: ${shortId(updates[updates.length - 1].driverId)}.`}
      </p>
    </div>
  )
}
