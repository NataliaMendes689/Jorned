import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { User } from './authService'
import { createSessionStore, memorySessionStore, SESSION_KEY } from './session'

const user: User = { name: 'Ana', email: 'ana@example.com', balanceInCents: 1000 }

const fakeTarget = () => {
  const listeners = new Set<(e: StorageEvent) => void>()
  return {
    addEventListener: vi.fn((_: string, l: (e: StorageEvent) => void) => listeners.add(l)),
    removeEventListener: vi.fn((_: string, l: (e: StorageEvent) => void) => listeners.delete(l)),
    emit: (key: string | null, newValue: string | null) =>
      listeners.forEach((l) => l({ key, newValue } as StorageEvent)),
  }
}

describe('createSessionStore', () => {
  beforeEach(() => localStorage.clear())

  it('salva e restaura o usuário', () => {
    const store = createSessionStore()
    store.save(user)
    expect(store.load()).toEqual(user)
    expect(JSON.parse(localStorage.getItem(SESSION_KEY) ?? 'null')).toMatchObject({
      version: 1,
      user,
    })
  })

  it('devolve null quando não há sessão', () => {
    expect(createSessionStore().load()).toBeNull()
  })

  it('expira depois do TTL e apaga a chave', () => {
    let now = 1_000
    const store = createSessionStore({ now: () => now, ttlMs: 100 })
    store.save(user)
    now = 1_099
    expect(store.load()).toEqual(user)
    now = 1_100
    expect(store.load()).toBeNull()
    expect(localStorage.getItem(SESSION_KEY)).toBeNull()
  })

  it.each([
    ['JSON inválido', '{not json'],
    ['versão desconhecida', JSON.stringify({ version: 2, expiresAt: 9e12, user })],
    ['formato do original', JSON.stringify({ login: true })],
    [
      'e-mail inválido',
      JSON.stringify({ version: 1, expiresAt: 9e12, user: { ...user, email: 'x' } }),
    ],
  ])('descarta %s sem quebrar', (_, raw) => {
    localStorage.setItem(SESSION_KEY, raw)
    expect(createSessionStore().load()).toBeNull()
    expect(localStorage.getItem(SESSION_KEY)).toBeNull()
  })

  it('funciona sem storage disponível', () => {
    const store = createSessionStore({ storage: null })
    store.save(user)
    store.clear()
    expect(store.load()).toBeNull()
  })

  it('não propaga exceções do storage (cota cheia, acesso bloqueado)', () => {
    const quebrado = {
      getItem: () => {
        throw new Error('blocked')
      },
      setItem: () => {
        throw new Error('QuotaExceededError')
      },
      removeItem: () => {
        throw new Error('blocked')
      },
    } as unknown as Storage
    const store = createSessionStore({ storage: quebrado })
    expect(() => store.save(user)).not.toThrow()
    expect(() => store.clear()).not.toThrow()
    expect(store.load()).toBeNull()
  })

  it('cai para "sem storage" quando o navegador bloqueia o acesso ao localStorage', () => {
    const spy = vi.spyOn(globalThis, 'localStorage', 'get').mockImplementation(() => {
      throw new Error('SecurityError')
    })
    const store = createSessionStore()
    spy.mockRestore()
    store.save(user)
    expect(store.load()).toBeNull()
  })

  it('avisa quando outra aba entra, sai ou limpa o storage, e ignora outras chaves', () => {
    const target = fakeTarget()
    const store = createSessionStore({ target: target as unknown as Window })
    const onChange = vi.fn()
    const unsubscribe = store.subscribe(onChange)

    target.emit(SESSION_KEY, JSON.stringify({ version: 1, expiresAt: 9e12, user }))
    target.emit(SESSION_KEY, null)
    target.emit(null, null)
    target.emit('outra-chave', 'x')
    expect(onChange.mock.calls).toEqual([[user], [null], [null]])

    unsubscribe()
    expect(target.removeEventListener).toHaveBeenCalledOnce()
  })
})

describe('memorySessionStore', () => {
  it('guarda apenas em memória', () => {
    const store = memorySessionStore()
    store.save(user)
    expect(store.load()).toEqual(user)
    store.clear()
    expect(store.load()).toBeNull()
    expect(store.subscribe(() => {})).toBeTypeOf('function')
  })
})
