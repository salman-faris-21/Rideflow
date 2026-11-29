import { rideClient } from './http'

export function createRide(rideRequest) {
  return rideClient.post('/api/rides', rideRequest).then((response) => response.data)
}

export function getRide(rideId) {
  return rideClient.get(`/api/rides/${rideId}`).then((response) => response.data)
}

export function getRidesByRider(riderId) {
  return rideClient.get(`/api/riders/${riderId}/rides`).then((response) => response.data)
}

export function getActiveRide(riderId) {
  return rideClient.get(`/api/riders/${riderId}/rides/active`).then((response) => response.data)
}

export function cancelRide(rideId) {
  return rideClient.patch(`/api/rides/${rideId}/cancel`).then((response) => response.data)
}
