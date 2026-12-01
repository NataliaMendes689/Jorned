import { describe, expect, it } from 'vitest'
import { authReducer, initialAuthState, type AuthState } from './authReducer'
import type { User } from './authService'

const user: User = { name: 'Ana', email: 'ana@example.com', balanceInCents: 100 }

describe('authReducer', () => {
  it('começa anônimo', () => {
    expect(initialAuthState).toEqual({ status: 'anonymous' })
  })

  it('entra em carregamento ao iniciar o login', () => {
    expect(authReducer(initialAuthState, { type: 'login/start' })).toEqual({ status: 'loading' })
  })

  it('não derruba uma sessão autenticada ao iniciar outro login', () => {
    const authenticated: AuthState = { status: 'authenticated', user }
    expect(authReducer(authenticated, { type: 'login/start' })).toBe(authenticated)
  })

  it('autentica com o usuário retornado', () => {
    expect(authReducer({ status: 'loading' }, { type: 'login/success', user })).toEqual({
      status: 'authenticated',
      user,
    })
  })

  it('guarda a mensagem de erro em caso de falha', () => {
    expect(authReducer({ status: 'loading' }, { type: 'login/failure', error: 'x' })).toEqual({
      status: 'error',
      error: 'x',
    })
  })

  it('volta ao estado anônimo no logout', () => {
    expect(authReducer({ status: 'authenticated', user }, { type: 'logout' })).toEqual(
      initialAuthState,
    )
  })
})
