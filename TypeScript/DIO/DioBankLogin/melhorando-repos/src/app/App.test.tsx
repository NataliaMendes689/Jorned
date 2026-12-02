import { screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DEMO_CREDENTIALS } from '../features/auth/authService'
import { renderApp } from '../test/renderApp'

const signIn = async (user: ReturnType<typeof renderApp>['user']) => {
  await user.type(screen.getByLabelText(/E-mail/), DEMO_CREDENTIALS.email)
  await user.type(screen.getByLabelText(/Senha/), DEMO_CREDENTIALS.password)
  await user.click(screen.getByRole('button', { name: 'Entrar' }))
}

describe('App', () => {
  it('renderiza apenas o card de login na página inicial', () => {
    renderApp()
    expect(screen.getByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
    expect(screen.getByRole('form', { name: 'Login' })).toBeInTheDocument()
  })

  it('redireciona visitantes anônimos da página da conta para o login', () => {
    renderApp({ route: '/conta' })
    expect(screen.getByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
    expect(screen.queryByText('Saldo disponível')).not.toBeInTheDocument()
  })

  it('leva à página da conta com o saldo após o login', async () => {
    const { user } = renderApp()
    await signIn(user)

    expect(await screen.findByRole('heading', { name: 'Olá, Visitante' })).toBeInTheDocument()
    expect(screen.getByText(/2\.500,75/)).toBeInTheDocument()
  })

  it('volta ao login depois de sair', async () => {
    const { user } = renderApp()
    await signIn(user)
    await user.click(await screen.findByRole('button', { name: 'Sair' }))

    expect(await screen.findByRole('heading', { name: 'Faça o login' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Sair' })).not.toBeInTheDocument()
  })

  it('mostra a página 404 para rotas desconhecidas', () => {
    renderApp({ route: '/nao-existe' })
    expect(screen.getByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Voltar para o início' })).toHaveAttribute('href', '/')
  })
})
