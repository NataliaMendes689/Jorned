import { describe, expect, it, vi } from 'vitest'
import { notifyWelcome, welcomeMessage } from './welcome'

describe('welcomeMessage', () => {
  it('retorna a mensagem padrão sem nome', () => {
    expect(welcomeMessage()).toBe('Bem-vinda ao Dio Bank!')
  })

  it('inclui o nome quando informado', () => {
    expect(welcomeMessage('Ana')).toBe('Bem-vinda ao Dio Bank, Ana!')
  })

  it('ignora espaços em volta do nome', () => {
    expect(welcomeMessage('  Ana  ')).toBe('Bem-vinda ao Dio Bank, Ana!')
  })

  it('trata nome só com espaços como ausente', () => {
    expect(welcomeMessage('   ')).toBe('Bem-vinda ao Dio Bank!')
  })
})

describe('notifyWelcome', () => {
  it('chama o notificador uma única vez com a mensagem de sucesso', () => {
    const notify = vi.fn()
    notifyWelcome(notify, 'Ana')
    expect(notify).toHaveBeenCalledTimes(1)
    expect(notify).toHaveBeenCalledWith({ title: 'Bem-vinda ao Dio Bank, Ana!', type: 'success' })
  })
})
