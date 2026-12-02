import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useReducer,
  type ReactNode,
} from 'react'
import { authReducer, initialAuthState, type AuthState } from './authReducer'
import type { AuthService, LoginResult } from './authService'
import type { Credentials } from './credentials'
import type { SessionStore } from './session'

interface AuthContextValue {
  state: AuthState
  login(credentials: Credentials): Promise<LoginResult>
  logout(): void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export const AuthProvider = ({
  service,
  session,
  children,
}: {
  service: AuthService
  session: SessionStore
  children: ReactNode
}) => {
  // Lazy initial state: a saved session is restored before the first render,
  // so a logged-in visitor never sees the login form flash on reload.
  const [state, dispatch] = useReducer(authReducer, session, (store): AuthState => {
    const user = store.load()
    return user ? { status: 'authenticated', user } : initialAuthState
  })

  // Another tab logged in or out: follow it.
  useEffect(
    () =>
      session.subscribe((user) =>
        dispatch(user ? { type: 'login/success', user } : { type: 'logout' }),
      ),
    [session],
  )

  const login = useCallback(
    async (credentials: Credentials) => {
      dispatch({ type: 'login/start' })
      const result = await service.login(credentials)
      if (result.ok) {
        session.save(result.user)
        dispatch({ type: 'login/success', user: result.user })
      } else {
        dispatch({ type: 'login/failure', error: result.error })
      }
      return result
    },
    [service, session],
  )

  const logout = useCallback(() => {
    session.clear()
    dispatch({ type: 'logout' })
  }, [session])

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
