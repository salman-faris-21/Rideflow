import { useState } from 'react'
import { useNavigate, useOutletContext } from 'react-router-dom'
import ErrorState from '../components/ErrorState'
import { createRide } from '../services/rideApi'
import { startDispatch } from '../services/dispatchApi'
import { getErrorMessage } from '../utils/errors'
import { isUuid } from '../utils/format'

const EMPTY_FORM = {
  pickupAddress: '',
  pickupLatitude: '',
  pickupLongitude: '',
  destinationAddress: '',
  destinationLatitude: '',
  destinationLongitude: '',
}

function Field({ label, children }) {
  return (
    <label className="block text-sm font-semibold text-ink">
      {label}
      <div className="mt-1">{children}</div>
    </label>
  )
}

const inputClass = 'w-full rounded-xl border border-line bg-white px-3 py-2 text-sm outline-none focus:border-pine'

export default function BookPage() {
  const { riderId } = useOutletContext()
  const [form, setForm] = useState(EMPTY_FORM)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [ride, setRide] = useState(null)
  const [dispatchResult, setDispatchResult] = useState(null)
  const [dispatchError, setDispatchError] = useState('')
  const [dispatching, setDispatching] = useState(false)

  function update(name, value) {
    setForm((current) => ({ ...current, [name]: value }))
  }

  function fillSample() {
    setForm({
      pickupAddress: 'MG Road, Bengaluru',
      pickupLatitude: '12.9716',
      pickupLongitude: '77.5946',
      destinationAddress: 'Koramangala, Bengaluru',
      destinationLatitude: '12.9352',
      destinationLongitude: '77.6245',
    })
  }

  async function onSubmit(event) {
    event.preventDefault()
    if (submitting) return
    setError('')
    setDispatchResult(null)
    setDispatchError('')

    if (!isUuid(riderId)) {
      setError('Enter a valid rider id before requesting a ride.')
      return
    }

    const pickupLatitude = Number(form.pickupLatitude)
    const pickupLongitude = Number(form.pickupLongitude)
    const destinationLatitude = Number(form.destinationLatitude)
    const destinationLongitude = Number(form.destinationLongitude)
    if (![pickupLatitude, pickupLongitude, destinationLatitude, destinationLongitude].every(Number.isFinite)) {
      setError('Pickup and destination coordinates must be numbers.')
      return
    }

    setSubmitting(true)
    try {
      const created = await createRide({
        riderId: riderId.trim(),
        pickupLatitude,
        pickupLongitude,
        pickupAddress: form.pickupAddress.trim(),
        destinationLatitude,
        destinationLongitude,
        destinationAddress: form.destinationAddress.trim(),
      })
      setRide(created)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  async function requestMatching() {
    if (!ride || dispatching) return
    setDispatching(true)
    setDispatchError('')
    try {
      const result = await startDispatch({
        rideId: ride.id,
        pickupLatitude: ride.pickupLatitude,
        pickupLongitude: ride.pickupLongitude,
      })
      setDispatchResult(result)
    } catch (err) {
      setDispatchError(getErrorMessage(err))
    } finally {
      setDispatching(false)
    }
  }

  return (
    <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_320px]">
      <section>
        <h1 className="font-display text-4xl font-semibold tracking-tight">Where to?</h1>
        <p className="mt-2 max-w-xl text-mute">
          The ride service stores addresses and coordinates. Creating a ride publishes a request. It does not assign a driver by itself.
        </p>

        <form onSubmit={onSubmit} className="mt-6 space-y-4 rounded-3xl border border-line bg-card p-5">
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Pickup address">
              <input className={inputClass} value={form.pickupAddress} onChange={(event) => update('pickupAddress', event.target.value)} placeholder="Street or place name" />
            </Field>
            <Field label="Destination address">
              <input className={inputClass} value={form.destinationAddress} onChange={(event) => update('destinationAddress', event.target.value)} placeholder="Street or place name" />
            </Field>
            <Field label="Pickup latitude">
              <input className={inputClass} inputMode="decimal" value={form.pickupLatitude} onChange={(event) => update('pickupLatitude', event.target.value)} placeholder="12.97160" required />
            </Field>
            <Field label="Pickup longitude">
              <input className={inputClass} inputMode="decimal" value={form.pickupLongitude} onChange={(event) => update('pickupLongitude', event.target.value)} placeholder="77.59460" required />
            </Field>
            <Field label="Destination latitude">
              <input className={inputClass} inputMode="decimal" value={form.destinationLatitude} onChange={(event) => update('destinationLatitude', event.target.value)} placeholder="12.93520" required />
            </Field>
            <Field label="Destination longitude">
              <input className={inputClass} inputMode="decimal" value={form.destinationLongitude} onChange={(event) => update('destinationLongitude', event.target.value)} placeholder="77.62450" required />
            </Field>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              type="submit"
              disabled={submitting}
              className="rounded-full bg-pine px-5 py-2.5 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60"
            >
              {submitting ? 'Requesting…' : 'Request ride'}
            </button>
            <button type="button" onClick={fillSample} className="rounded-full border border-line px-5 py-2.5 text-sm font-semibold">
              Fill sample coordinates
            </button>
          </div>
          {error && <ErrorState message={error} />}
        </form>
      </section>

      <aside className="space-y-4">
        <div className="rounded-3xl border border-line bg-[#1c1917] p-5 text-[#f6f1e8]">
          <p className="text-xs font-semibold uppercase tracking-wide text-[#d6d3d1]">Map</p>
          <div className="mt-4 grid h-40 place-items-center rounded-2xl border border-dashed border-[#44403c] text-center text-sm text-[#d6d3d1]">
            {ride ? (
              <p>
                {ride.pickupAddress || 'Pickup'}
                <span className="mx-2 text-[#a8a29e]">→</span>
                {ride.destinationAddress || 'Destination'}
              </p>
            ) : (
              <p>Coordinates appear here after you request a ride. The backend does not return a map.</p>
            )}
          </div>
        </div>

        {ride ? (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold">Created ride</h2>
              <StatusBadge status={ride.status} />
            </div>
            <RideSummary ride={ride} />
            <RideTimeline status={ride.status} />
            <p className="text-sm text-mute">
              Ride responses do not include a driver. Status changes after dispatch and the ride service update this record.
            </p>
            <div className="flex flex-wrap gap-2">
              <Link to={`/rides/${ride.id}`} className="rounded-full bg-ink px-4 py-2 text-sm font-semibold text-white">
                Track this ride
              </Link>
              <button
                type="button"
                onClick={requestMatching}
                disabled={dispatching}
                className="rounded-full border border-line px-4 py-2 text-sm font-semibold disabled:opacity-60"
              >
                {dispatching ? 'Starting…' : 'Start dispatch'}
              </button>
            </div>
            {dispatchError && <ErrorState message={dispatchError} onRetry={requestMatching} />}
            {dispatchResult && (
              <div className="rounded-2xl border border-line bg-card p-4 text-sm">
                <p className="font-semibold">Dispatch response</p>
                <p className="mt-2">Status: {dispatchResult.status || '—'}</p>
                <p>Attempts: {dispatchResult.attemptCount ?? '—'}</p>
                <p className="font-mono text-xs text-mute">Dispatch {dispatchResult.dispatchId}</p>
              </div>
            )}
          </div>
        ) : (
          <p className="text-sm text-mute">The created ride id and status will show here after the ride service accepts the request.</p>
        )}
      </aside>
    </div>
  )
}
