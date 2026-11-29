export function getErrorMessage(error) {
  if (!error) return 'Something went wrong.'
  if (!error.response) {
    return 'Cannot reach the service. Check that it is running and try again.'
  }

  const { status, data } = error.response
  if (typeof data === 'string' && data.trim()) return data
  if (data && typeof data.message === 'string' && data.message.trim()) return data.message
  if (data && typeof data.error === 'string' && data.error.trim()) {
    return `${data.error} (${status})`
  }
  return `Request failed (${status}).`
}

export function isNoActiveRide(error) {
  const message = error?.response?.data?.message
  if (typeof message === 'string' && message.toLowerCase().includes('no active ride')) {
    return true
  }
  return error?.response?.status === 500 || error?.response?.status === 404
}
