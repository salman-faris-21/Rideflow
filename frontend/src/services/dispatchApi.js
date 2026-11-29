import { dispatchClient } from './http'

export function startDispatch(dispatchRequest) {
  return dispatchClient.post('/api/dispatches/start', dispatchRequest).then((response) => response.data)
}

export function getRideTracking(rideId) {
  return dispatchClient.get(`/api/dispatches/rides/${rideId}`).then((response) => response.data)
}
