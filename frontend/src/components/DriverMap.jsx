import { useEffect, useRef } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

const DEFAULT_CENTER = [12.9716, 77.5946]

function markerIcon(color) {
  return L.divIcon({
    className: '',
    html: `<span style="display:block;width:16px;height:16px;border-radius:999px;background:${color};border:2px solid white;box-shadow:0 0 0 4px rgba(28,25,23,0.15)"></span>`,
    iconSize: [16, 16],
    iconAnchor: [8, 8],
  })
}

function placeFixedMarker(map, markerRef, point, color, label) {
  if (!point || !Number.isFinite(point[0]) || !Number.isFinite(point[1])) {
    if (markerRef.current) {
      markerRef.current.remove()
      markerRef.current = null
    }
    return
  }
  if (markerRef.current) {
    markerRef.current.setLatLng(point)
    return
  }
  markerRef.current = L.marker(point, { icon: markerIcon(color) }).addTo(map).bindPopup(label)
}

export default function DriverMap({ locations, center, pickup, destination }) {
  const containerRef = useRef(null)
  const mapRef = useRef(null)
  const markersRef = useRef(new Map())
  const pickupRef = useRef(null)
  const destinationRef = useRef(null)

  useEffect(() => {
    const start = Array.isArray(center) ? center : DEFAULT_CENTER
    const map = L.map(containerRef.current).setView(start, 13)
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
    }).addTo(map)
    mapRef.current = map
    return () => {
      map.remove()
      mapRef.current = null
      markersRef.current.clear()
    }
  }, [])

  useEffect(() => {
    const map = mapRef.current
    if (!map) return

    placeFixedMarker(map, pickupRef, pickup, '#1c1917', 'Pickup')
    placeFixedMarker(map, destinationRef, destination, '#b45309', 'Destination')

    const seen = new Set()
    for (const location of Object.values(locations)) {
      if (!Number.isFinite(location.latitude) || !Number.isFinite(location.longitude)) continue
      seen.add(location.driverId)
      const latLng = [location.latitude, location.longitude]
      const existing = markersRef.current.get(location.driverId)
      if (existing) {
        existing.setLatLng(latLng)
      } else {
        const marker = L.marker(latLng, { icon: markerIcon('#0f6e56') })
          .addTo(map)
          .bindPopup(location.driverId)
        markersRef.current.set(location.driverId, marker)
      }
      map.panTo(latLng)
    }

    for (const [driverId, marker] of markersRef.current) {
      if (!seen.has(driverId)) {
        marker.remove()
        markersRef.current.delete(driverId)
      }
    }
  }, [locations, pickup, destination])

  return <div ref={containerRef} className="h-[420px] w-full rounded-3xl" />
}
