import type { User } from './authService'

export type AuthState =
  | { status: 'anonymous' }
  | { status: 'loading' }
  | { status: 'authenticated'; user: User }
  | { status: 'error'; error: string }

export type AuthAction =
  | { type: 'login/start' }
  | { type: 'login/success'; user: User }
  | { type: 'login/failure'; error: string }
  | { type: 'logout' }

export const initialAuthState: AuthState = { status: 'anonymous' }

/** Pure state machine for the session; every transition is covered by unit tests. */
export const authReducer = (state: AuthState, action: AuthAction): AuthState => {
  switch (action.type) {
    case 'login/start':
      return state.status === 'authenticated' ? state : { status: 'loading' }
    case 'login/success':
      return { status: 'authenticated', user: action.user }
    case 'login/failure':
      return { status: 'error', error: action.error }
    case 'logout':
      return initialAuthState
  }
}
