import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { toaster } from '../../components/ui/toaster'
import { renderApp } from '../../test/renderApp'
import { DEMO_CREDENTIALS, type AuthService } from './authService'

describe('LoginForm', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('associa cada campo ao seu rótulo', () => {
    renderApp()
    expect(screen.getByLabelText(/E-mail/)).toHaveAttribute('type', 'email')
    expect(screen.getByLabelText(/Senha/)).toHaveAttribute('type', 'password')
  })

  it('mostra as mensagens de validação sem chamar o serviço', async () => {
    const service: AuthService = { login: vi.fn() }
    const { user } = renderApp({ authService: service })

    await user.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByText('Informe o seu e-mail.')).toBeInTheDocument()
    expect(screen.getByText('A senha precisa ter ao menos 6 caracteres.')).toBeInTheDocument()
    expect(screen.getByLabelText(/E-mail/)).toHaveAttribute('aria-invalid', 'true')
    expect(service.login).not.toHaveBeenCalled()
  })

  it('mostra erro genérico quando as credenciais estão erradas', async () => {
    const { user } = renderApp()
    await user.type(screen.getByLabelText(/E-mail/), DEMO_CREDENTIALS.email)
    await user.type(screen.getByLabelText(/Senha/), 'senha-errada')
    await user.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha incorretos.')
    expect(screen.getByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
  })

  it('desabilita o botão enquanto o login está em andamento', async () => {
    let finish: () => void = () => {}
    const service: AuthService = {
      login: () =>
        new Promise((resolve) => {
          finish = () => resolve({ ok: false, error: 'E-mail ou senha incorretos.' })
        }),
    }
    const { user } = renderApp({ authService: service })
    await user.type(screen.getByLabelText(/E-mail/), DEMO_CREDENTIALS.email)
    await user.type(screen.getByLabelText(/Senha/), DEMO_CREDENTIALS.password)
    await user.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('button', { name: /Entrando/ })).toBeDisabled()
    finish()
    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })

  it('exibe a mensagem de boas-vindas em um toast ao entrar', async () => {
    const create = vi.spyOn(toaster, 'create')
    const { user } = renderApp()
    await user.type(screen.getByLabelText(/E-mail/), DEMO_CREDENTIALS.email)
    await user.type(screen.getByLabelText(/Senha/), DEMO_CREDENTIALS.password)
    await user.click(screen.getByRole('button', { name: 'Entrar' }))

    await screen.findByText('Saldo disponível')
    expect(create).toHaveBeenCalledWith({
      title: 'Bem-vinda ao Dio Bank, Visitante!',
      type: 'success',
    })
  })
})
