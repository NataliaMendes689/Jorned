import type { ReactNode } from 'react'
import { Navigate } from 'react-router'
import { useAuth } from './AuthContext'

/** Sends anonymous visitors back to the login page instead of rendering private content. */
export const RequireAuth = ({ children }: { children: ReactNode }) => {
  const { state } = useAuth()
  return state.status === 'authenticated' ? children : <Navigate to="/" replace />
}
