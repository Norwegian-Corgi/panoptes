import axios from 'axios'
import { logout, token } from '../auth/session'

const baseURL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

export const http = axios.create({
  baseURL,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use((config) => {
  if (token.value) {
    config.headers.Authorization = `Bearer ${token.value}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    // 401 on any authenticated request: session is dead. Nuke and redirect.
    // Skip the /login endpoint itself so callers can surface "bad credentials".
    const url = error.config?.url ?? ''
    if (error.response?.status === 401 && !url.includes('/api/auth/login')) {
      logout()
      const current = window.location.pathname + window.location.search
      const target = current !== '/login'
        ? `/login?redirect=${encodeURIComponent(current)}`
        : '/login'
      window.location.assign(target)
    }
    return Promise.reject(error)
  }
)
