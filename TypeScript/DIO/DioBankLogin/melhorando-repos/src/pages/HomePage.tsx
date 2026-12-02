import { Navigate } from 'react-router'
import { LoginCard } from '../components/LoginCard'
import { useAuth } from '../features/auth/AuthContext'

/** Login page. A visitor with a saved session goes straight to the account. */
export const HomePage = () => {
  const { state } = useAuth()
  return state.status === 'authenticated' ? <Navigate to="/conta" replace /> : <LoginCard />
}
