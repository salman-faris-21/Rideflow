import { Client } from '@stomp/stompjs'
import { useCallback, useEffect, useRef, useState } from 'react'
import { driverWebSocketUrl } from '../config/services'

export function useDriverLocationStream() {
  const clientRef = useRef(null)
  const [status, setStatus] = useState('connecting')
  const [error, setError] = useState('')
  const [locations, setLocations] = useState({})

  useEffect(() => {
    const client = new Client({
      brokerURL: driverWebSocketUrl(),
      reconnectDelay: 3000,
      onConnect: () => {
        setStatus('connected')
        setError('')
        client.subscribe('/topic/drivers/locations', (message) => {
          const update = JSON.parse(message.body)
          if (!update?.driverId) return
          setLocations((current) => ({
            ...current,
            [update.driverId]: {
              driverId: update.driverId,
              latitude: Number(update.latitude),
              longitude: Number(update.longitude),
            },
          }))
        })
      },
      onStompError: (frame) => {
        setError(frame.headers?.message || 'The driver service rejected the location update.')
      },
      onWebSocketClose: () => {
        setStatus('disconnected')
      },
    })

    client.onWebSocketError = () => {
      setStatus('disconnected')
      setError('Cannot reach the driver WebSocket on port 8082.')
    }

    client.activate()
    clientRef.current = client

    return () => {
      client.deactivate()
      clientRef.current = null
    }
  }, [])

  const publishLocation = useCallback((driverId, latitude, longitude) => {
    const client = clientRef.current
    if (!client?.connected) {
      throw new Error('WebSocket is not connected.')
    }
    client.publish({
      destination: `/app/drivers/${driverId}/location`,
      body: JSON.stringify({ latitude, longitude }),
    })
  }, [])

  return { status, error, locations, publishLocation }
}
