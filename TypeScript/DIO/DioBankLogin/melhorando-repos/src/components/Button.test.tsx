import { screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { renderWithProviders } from '../test/renderApp'
import { Button } from './Button'

describe('Button', () => {
  it('chama o onClick recebido por props', async () => {
    const onClick = vi.fn()
    const { user } = renderWithProviders(<Button onClick={onClick}>Clique</Button>)
    await user.click(screen.getByRole('button', { name: 'Clique' }))
    expect(onClick).toHaveBeenCalledTimes(1)
  })

  it('é do tipo button por padrão, para não enviar formulários sem querer', () => {
    renderWithProviders(<Button>Ação</Button>)
    expect(screen.getByRole('button', { name: 'Ação' })).toHaveAttribute('type', 'button')
  })

  it('fica desabilitado e não dispara o onClick enquanto carrega', async () => {
    const onClick = vi.fn()
    const { user } = renderWithProviders(
      <Button onClick={onClick} loading loadingText="Enviando...">
        Enviar
      </Button>,
    )
    const button = screen.getByRole('button', { name: /Enviando/ })
    expect(button).toBeDisabled()
    await user.click(button)
    expect(onClick).not.toHaveBeenCalled()
  })
})
