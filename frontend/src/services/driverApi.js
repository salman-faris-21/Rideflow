import { driverClient } from './http'

export function registerDriver(driverRequest) {
  return driverClient.post('/api/drivers', driverRequest).then((response) => response.data)
}

export function getDriver(driverId) {
  return driverClient.get(`/api/drivers/${driverId}`).then((response) => response.data)
}

export function getAvailableDrivers() {
  return driverClient.get('/api/drivers/available').then((response) => response.data)
}

export function findNearbyDrivers({ longitude, latitude, radiusKm }) {
  return driverClient
    .get('/api/drivers/nearby', {
      params: { longitude, latitude, radiusKm },
    })
    .then((response) => response.data)
}
