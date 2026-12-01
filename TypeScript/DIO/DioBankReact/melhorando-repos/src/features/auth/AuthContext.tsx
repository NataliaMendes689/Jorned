import { createContext, useCallback, useContext, useMemo, useReducer, type ReactNode } from 'react'
import { authReducer, initialAuthState, type AuthState } from './authReducer'
import type { AuthService, LoginResult } from './authService'
import type { Credentials } from './credentials'

interface AuthContextValue {
  state: AuthState
  login(credentials: Credentials): Promise<LoginResult>
  logout(): void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export const AuthProvider = ({
  service,
  children,
}: {
  service: AuthService
  children: ReactNode
}) => {
  const [state, dispatch] = useReducer(authReducer, initialAuthState)

  const login = useCallback(
    async (credentials: Credentials) => {
      dispatch({ type: 'login/start' })
      const result = await service.login(credentials)
      dispatch(
        result.ok
          ? { type: 'login/success', user: result.user }
          : { type: 'login/failure', error: result.error },
      )
      return result
    },
    [service],
  )

  const logout = useCallback(() => dispatch({ type: 'logout' }), [])
  const value = useMemo(() => ({ state, login, logout }), [state, login, logout])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = (): AuthContextValue => {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth precisa ser usado dentro de <AuthProvider>.')
  }
  return context
}
