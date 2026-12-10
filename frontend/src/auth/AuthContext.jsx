import { useState } from 'react'
import api from '../api/client'
import { AuthContext } from './context'

function readStoredUser() {
  try {
    return JSON.parse(sessionStorage.getItem('user') || 'null')
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readStoredUser)

  async function login(credentials) {
    const { data } = await api.post('/auth/login', credentials)
    sessionStorage.setItem('accessToken', data.accessToken)
    sessionStorage.setItem('user', JSON.stringify(data.user))
    setUser(data.user)
    return data.user
  }

  async function register(credentials) {
    const { data } = await api.post('/auth/register', credentials)
    return data
  }

  async function logout() {
    try {
      await api.post('/auth/logout')
    } finally {
      sessionStorage.removeItem('accessToken')
      sessionStorage.removeItem('user')
      setUser(null)
    }
  }

  return <AuthContext.Provider value={{ user, login, register, logout }}>{children}</AuthContext.Provider>
}
