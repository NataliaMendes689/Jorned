import type { Credentials } from './credentials'

export interface User {
  name: string
  email: string
  balanceInCents: number
}

export type LoginResult = { ok: true; user: User } | { ok: false; error: string }

export interface AuthService {
  login(credentials: Credentials): Promise<LoginResult>
}

/** Demo-only credentials: public on purpose, they unlock synthetic data and nothing else. */
export const DEMO_CREDENTIALS = { email: 'dio@example.com', password: 'dio-demo-123' } as const

const DEMO_USER: User = { name: 'Visitante', email: DEMO_CREDENTIALS.email, balanceInCents: 250075 }

/**
 * In-memory authentication. Wrong e-mail and wrong password return the same message,
 * so the form never reveals which accounts exist.
 */
export const createDemoAuthService = (latencyMs = 400): AuthService => ({
  async login({ email, password }) {
    await new Promise((resolve) => setTimeout(resolve, latencyMs))
    const sameEmail = email.trim().toLowerCase() === DEMO_CREDENTIALS.email
    if (sameEmail && password === DEMO_CREDENTIALS.password) {
      return { ok: true, user: DEMO_USER }
    }
    return { ok: false, error: 'E-mail ou senha incorretos.' }
  },
})
