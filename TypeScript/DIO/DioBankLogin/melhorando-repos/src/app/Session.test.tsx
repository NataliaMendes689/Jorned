import { act, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DEMO_CREDENTIALS, type User } from '../features/auth/authService'
import { memorySessionStore, type SessionStore } from '../features/auth/session'
import { renderApp } from '../test/renderApp'

const saved: User = { name: 'Visitante', email: DEMO_CREDENTIALS.email, balanceInCents: 250075 }

const sessionWith = (user: User | null) => {
  const store = memorySessionStore()
  if (user) store.save(user)
  return store
}

/** Session whose cross-tab callback can be triggered by the test. */
const controllableSession = (user: User | null) => {
  const store = sessionWith(user)
  let notify: (u: User | null) => void = () => {}
  const session: SessionStore = {
    ...store,
    subscribe: (cb) => {
      notify = cb
      return () => {}
    },
  }
  return { session, otherTab: (u: User | null) => act(() => notify(u)) }
}

describe('sessão persistida', () => {
  it('pula a tela de login quando já existe uma sessão salva', async () => {
    renderApp({ session: sessionWith(saved) })
    expect(await screen.findByText('Saldo disponível')).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Faça o login' })).not.toBeInTheDocument()
  })

  it('salva a sessão ao entrar e apaga ao sair', async () => {
    const session = sessionWith(null)
    const { user } = renderApp({ session })
    await user.type(screen.getByLabelText(/E-mail/), DEMO_CREDENTIALS.email)
    await user.type(screen.getByLabelText(/Senha/), DEMO_CREDENTIALS.password)
    await user.click(screen.getByRole('button', { name: 'Entrar' }))
    await screen.findByText('Saldo disponível')
    expect(session.load()).toEqual(saved)

    await user.click(screen.getByRole('button', { name: 'Sair' }))
    expect(session.load()).toBeNull()
    expect(await screen.findByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
  })

  it('não salva nada quando a senha está errada', async () => {
    const session = sessionWith(null)
    const { user } = renderApp({ session })
    await user.type(screen.getByLabelText(/E-mail/), DEMO_CREDENTIALS.email)
    await user.type(screen.getByLabelText(/Senha/), 'senha-errada')
    await user.click(screen.getByRole('button', { name: 'Entrar' }))
    await screen.findByRole('alert')
    expect(session.load()).toBeNull()
  })

  it('acompanha login e logout feitos em outra aba', async () => {
    const { session, otherTab } = controllableSession(null)
    renderApp({ session })
    expect(screen.getByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()

    otherTab(saved)
    expect(await screen.findByText('Saldo disponível')).toBeInTheDocument()

    otherTab(null)
    expect(await screen.findByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
  })
})

describe('página de perfil', () => {
  it('mostra nome e e-mail para quem está logado', async () => {
    renderApp({ route: '/perfil', session: sessionWith(saved) })
    expect(await screen.findByRole('heading', { name: 'Informações da conta' })).toBeInTheDocument()
    expect(screen.getByText('Visitante')).toBeInTheDocument()
    expect(screen.getByText(DEMO_CREDENTIALS.email)).toBeInTheDocument()
  })

  it('mantém na tela de login quem não está logado', async () => {
    renderApp({ route: '/perfil' })
    expect(await screen.findByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
    expect(screen.queryByText('Informações da conta')).not.toBeInTheDocument()
  })

  it('é acessível pelo link "Minha conta" e volta para a conta', async () => {
    const { user } = renderApp({ route: '/conta', session: sessionWith(saved) })
    await user.click(await screen.findByRole('link', { name: 'Minha conta' }))
    expect(await screen.findByRole('heading', { name: 'Informações da conta' })).toBeInTheDocument()
    await user.click(screen.getByRole('link', { name: 'Voltar para a conta' }))
    expect(await screen.findByText('Saldo disponível')).toBeInTheDocument()
  })
})
