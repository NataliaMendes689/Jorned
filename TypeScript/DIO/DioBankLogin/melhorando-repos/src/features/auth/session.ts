import { z } from 'zod'
import type { User } from './authService'

export const SESSION_KEY = 'diobank:session:v1'
export const DEFAULT_TTL_MS = 8 * 60 * 60 * 1000

const sessionSchema = z.object({
  version: z.literal(1),
  expiresAt: z.number().int().positive(),
  user: z.object({
    name: z.string().min(1),
    email: z.email(),
    balanceInCents: z.number().int().nonnegative(),
  }),
})

export interface SessionStore {
  /** Returns the saved user, or null when there is none, it expired or it is corrupted. */
  load(): User | null
  save(user: User): void
  clear(): void
  /** Notifies when another tab logs in or out. Returns the unsubscribe function. */
  subscribe(onChange: (user: User | null) => void): () => void
}

interface SessionStoreOptions {
  storage?: Storage | null
  now?: () => number
  ttlMs?: number
  target?: Pick<Window, 'addEventListener' | 'removeEventListener'>
}

const browserStorage = (): Storage | null => {
  try {
    return globalThis.localStorage ?? null
  } catch {
    return null // Safari in private mode or blocked site data
  }
}

/**
 * Persists the session in localStorage with a versioned key, a schema check and an
 * expiry date. Anything unexpected in storage is treated as "no session" and removed,
 * so a corrupted or tampered value can never crash the app or fake a login shape.
 */
export const createSessionStore = ({
  storage = browserStorage(),
  now = Date.now,
  ttlMs = DEFAULT_TTL_MS,
  target = globalThis.window,
}: SessionStoreOptions = {}): SessionStore => {
  const safely = <T>(action: () => T, fallback: T): T => {
    try {
      return action()
    } catch {
      return fallback
    }
  }

  const clear = () => safely(() => storage?.removeItem(SESSION_KEY), undefined)

  const parse = (raw: string | null): User | null => {
    if (raw === null) return null
    const result = sessionSchema.safeParse(safely(() => JSON.parse(raw) as unknown, null))
    if (!result.success || result.data.expiresAt <= now()) {
      clear()
      return null
    }
    return result.data.user
  }

  return {
    load: () => parse(safely(() => storage?.getItem(SESSION_KEY) ?? null, null)),
    save(user) {
      const value = { version: 1, expiresAt: now() + ttlMs, user }
      safely(() => storage?.setItem(SESSION_KEY, JSON.stringify(value)), undefined)
    },
    clear,
    subscribe(onChange) {
      const listener = (event: StorageEvent) => {
        if (event.key === SESSION_KEY || event.key === null) onChange(parse(event.newValue))
      }
      target.addEventListener('storage', listener)
      return () => target.removeEventListener('storage', listener)
    },
  }
}

/** For tests and for environments where persistence must be off. */
export const memorySessionStore = (): SessionStore => {
  let saved: User | null = null
  return {
    load: () => saved,
    save: (user) => {
      saved = user
    },
    clear: () => {
      saved = null
    },
    subscribe: () => () => {},
  }
}
