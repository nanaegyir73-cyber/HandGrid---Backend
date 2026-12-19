const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api').replace(/\/$/, '')

export class ApiError extends Error {
  constructor(message, errors = []) {
    super(message)
    this.name = 'ApiError'
    this.errors = errors
  }
}

function getAccessToken() {
  return localStorage.getItem('accessToken') || localStorage.getItem('handygrid_token')
}

async function request(path, { method = 'GET', body, headers = {} } = {}) {
  const token = getAccessToken()
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: {
      Accept: 'application/json',
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body ? JSON.stringify(body) : undefined,
  })

  let payload
  try {
    payload = await response.json()
  } catch {
    payload = null
  }

  if (!response.ok || payload?.success === false) {
    const message = payload?.message || `Request failed (${response.status})`
    throw new ApiError(message, payload?.errors || [])
  }

  return payload?.data ?? payload
}

export const providerApi = {
  getProfile: () => request('/providers/me'),
  updateProfile: (profile) => request('/providers/me', { method: 'PUT', body: profile }),
  updateAvailability: (availability) =>
    request('/providers/me/availability', { method: 'PATCH', body: availability }),
  getServices: () => request('/providers/me/services'),
  addService: (service) =>
    request('/providers/me/services', { method: 'POST', body: service }),
  updateService: (id, service) =>
    request(`/providers/me/services/${id}`, { method: 'PUT', body: service }),
  removeService: (id) =>
    request(`/providers/me/services/${id}`, { method: 'DELETE' }),
  getJobs: () => request('/providers/me/jobs'),
  transitionJob: (id, action, reason) =>
    request(`/jobs/${id}/${action}`, {
      method: 'PATCH',
      body: reason ? { reason } : undefined,
    }),
}
