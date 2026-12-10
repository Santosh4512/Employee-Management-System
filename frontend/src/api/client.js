import axios from 'axios'

const apiBaseUrl = (import.meta.env.VITE_API_URL || 'http://localhost:8080/api').replace(/\/+$/, '')

const api = axios.create({
  baseURL: apiBaseUrl,
  timeout: 65000,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const accessToken = sessionStorage.getItem('accessToken')
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const requestUrl = error.config?.url || ''
    const isAuthAttempt = requestUrl.startsWith('/auth/login') || requestUrl.startsWith('/auth/register')
    if (error.response?.status === 401 && !isAuthAttempt && sessionStorage.getItem('accessToken')) {
      sessionStorage.removeItem('accessToken')
      sessionStorage.removeItem('user')
      if (window.location.pathname !== '/login') {
        window.location.replace('/login')
      }
    }
    return Promise.reject(error)
  },
)

export function getErrorMessage(error) {
  if (error.code === 'ECONNABORTED' || (!error.response && error.message === 'Network Error')) {
    return 'Unable to reach the server. If the backend is waking up from idle sleep, please wait a moment and try again.'
  }
  return error.response?.data?.message || 'Something went wrong. Please try again.'
}

export default api
