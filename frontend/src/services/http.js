import axios from 'axios'
import { serviceConfig } from '../config/services'

function createClient(baseURL) {
  return axios.create({
    baseURL,
    timeout: 15000,
    headers: { 'Content-Type': 'application/json' },
  })
}

export const rideClient = createClient(serviceConfig.ride)
export const driverClient = createClient(serviceConfig.driver)
export const dispatchClient = createClient(serviceConfig.dispatch)
