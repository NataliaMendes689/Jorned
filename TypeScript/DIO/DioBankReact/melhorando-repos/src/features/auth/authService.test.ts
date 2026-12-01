import { describe, expect, it } from 'vitest'
import { DEMO_CREDENTIALS, createDemoAuthService } from './authService'

const service = createDemoAuthService(0)

describe('createDemoAuthService', () => {
  it('autentica a conta de demonstração', async () => {
    const result = await service.login(DEMO_CREDENTIALS)
    expect(result).toMatchObject({ ok: true, user: { email: 'dio@example.com' } })
  })

  it('aceita o e-mail com maiúsculas e espaços', async () => {
    const result = await service.login({
      email: ' DIO@Example.com ',
      password: DEMO_CREDENTIALS.password,
    })
    expect(result.ok).toBe(true)
  })

  it('recusa senha errada com mensagem genérica', async () => {
    const result = await service.login({ email: DEMO_CREDENTIALS.email, password: 'errada1' })
    expect(result).toEqual({ ok: false, error: 'E-mail ou senha incorretos.' })
  })

  it('usa a mesma mensagem para e-mail inexistente, sem revelar quais contas existem', async () => {
    const result = await service.login({
      email: 'outra@example.com',
      password: DEMO_CREDENTIALS.password,
    })
    expect(result).toEqual({ ok: false, error: 'E-mail ou senha incorretos.' })
  })
})
