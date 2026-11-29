import { useEffect, useState } from 'react'

const STORAGE_KEY = 'rideflow.riderId'

function readStoredRiderId() {
  const stored = window.localStorage.getItem(STORAGE_KEY)
  if (stored) return stored
  const created = crypto.randomUUID()
  window.localStorage.setItem(STORAGE_KEY, created)
  return created
}

export function useRiderId() {
  const [riderId, setRiderId] = useState(readStoredRiderId)

  useEffect(() => {
    if (riderId) {
      window.localStorage.setItem(STORAGE_KEY, riderId.trim())
    }
  }, [riderId])

  return [riderId, setRiderId]
}
