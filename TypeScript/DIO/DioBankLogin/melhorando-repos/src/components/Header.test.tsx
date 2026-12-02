import { screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../test/renderApp'

describe('Header', () => {
  it('mostra o título da aplicação como link para o início', () => {
    renderApp()
    const heading = screen.getByRole('heading', { level: 1, name: 'Dio Bank' })
    expect(heading.querySelector('a')).toHaveAttribute('href', '/')
  })

  it('alterna o tema e atualiza o rótulo acessível do botão', async () => {
    const { user } = renderApp()
    await user.click(screen.getByRole('button', { name: 'Ativar tema escuro' }))
    expect(await screen.findByRole('button', { name: 'Ativar tema claro' })).toBeInTheDocument()
    expect(document.documentElement).toHaveClass('dark')
  })

  it('não mostra o botão Sair para visitantes anônimos', () => {
    renderApp()
    expect(screen.queryByRole('button', { name: 'Sair' })).not.toBeInTheDocument()
  })
})
