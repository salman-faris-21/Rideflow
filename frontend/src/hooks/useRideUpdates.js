import { Client } from '@stomp/stompjs'
import { useEffect, useState } from 'react'
import { dispatchWebSocketUrl } from '../config/services'

export function useRideUpdates(rideId) {
  const [status, setStatus] = useState('connecting')
  const [error, setError] = useState('')
  const [update, setUpdate] = useState(null)

  useEffect(() => {
    if (!rideId) return undefined

    const client = new Client({
      brokerURL: dispatchWebSocketUrl(),
      reconnectDelay: 3000,
      onConnect: () => {
        setStatus('connected')
        setError('')
        client.subscribe(`/topic/rides/${rideId}`, (message) => {
          const body = JSON.parse(message.body)
          if (body?.rideId !== rideId) return
          setUpdate(body)
        })
      },
      onStompError: (frame) => {
        setError(frame.headers?.message || 'The ride update channel rejected the subscription.')
      },
      onWebSocketClose: () => {
        setStatus('disconnected')
      },
    })

    client.onWebSocketError = () => {
      setStatus('disconnected')
      setError('Cannot reach the ride update channel on port 8083.')
    }

    client.activate()
    return () => {
      client.deactivate()
    }
  }, [rideId])

  return { status, error, update }
}
