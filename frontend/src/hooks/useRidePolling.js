import { useCallback, useEffect, useState } from 'react'
import { getRide } from '../services/rideApi'
import { getErrorMessage } from '../utils/errors'
import { TERMINAL_RIDE_STATUSES } from '../utils/format'

export function useRidePolling(rideId) {
  const [ride, setRide] = useState(null)
  const [loading, setLoading] = useState(Boolean(rideId))
  const [error, setError] = useState('')

  const refresh = useCallback(async () => {
    if (!rideId) return null
    try {
      const next = await getRide(rideId)
      setRide(next)
      setError('')
      return next
    } catch (err) {
      setError(getErrorMessage(err))
      return null
    } finally {
      setLoading(false)
    }
  }, [rideId])

  useEffect(() => {
    if (!rideId) return undefined

    let stopped = false
    let timer

    async function tick() {
      const next = await refresh()
      if (stopped || (next && TERMINAL_RIDE_STATUSES.has(next.status))) return
      timer = window.setTimeout(tick, 5000)
    }

    setLoading(true)
    tick()

    return () => {
      stopped = true
      window.clearTimeout(timer)
    }
  }, [rideId, refresh])

  return { ride, loading, error, refresh }
}
