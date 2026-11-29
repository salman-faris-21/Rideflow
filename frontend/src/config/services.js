export const serviceConfig = {
  ride: import.meta.env.VITE_RIDE_API_URL || '/ride-service',
  driver: import.meta.env.VITE_DRIVER_API_URL || '/driver-service',
  dispatch: import.meta.env.VITE_DISPATCH_API_URL || '/dispatch-service',
  driverWsPath: import.meta.env.VITE_DRIVER_WS_URL || '/driver-ws/ws',
  dispatchWsPath: import.meta.env.VITE_DISPATCH_WS_URL || '/dispatch-ws/ws',
}

function browserWebSocketUrl(configured) {
  if (configured.startsWith('ws://') || configured.startsWith('wss://')) {
    return configured
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}${configured}`
}

export function driverWebSocketUrl() {
  return browserWebSocketUrl(serviceConfig.driverWsPath)
}

export function dispatchWebSocketUrl() {
  return browserWebSocketUrl(serviceConfig.dispatchWsPath)
}
