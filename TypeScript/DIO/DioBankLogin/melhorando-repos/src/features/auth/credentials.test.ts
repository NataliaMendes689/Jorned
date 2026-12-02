import { describe, expect, it } from 'vitest'
import { credentialsSchema } from './credentials'

const messagesFor = (input: unknown) => {
  const result = credentialsSchema.safeParse(input)
  return result.success ? [] : result.error.issues.map((issue) => issue.message)
}

describe('credentialsSchema', () => {
  it('aceita e-mail e senha válidos e remove espaços do e-mail', () => {
    const result = credentialsSchema.parse({ email: '  dio@example.com ', password: '123456' })
    expect(result.email).toBe('dio@example.com')
  })

  it('exige o e-mail', () => {
    expect(messagesFor({ email: '', password: '123456' })).toEqual(['Informe o seu e-mail.'])
  })

  it('rejeita e-mail mal formado', () => {
    expect(messagesFor({ email: 'dio.example.com', password: '123456' })).toEqual([
      'Informe um e-mail válido.',
    ])
  })

  it('exige senha com ao menos 6 caracteres', () => {
    expect(messagesFor({ email: 'dio@example.com', password: '12345' })).toEqual([
      'A senha precisa ter ao menos 6 caracteres.',
    ])
  })

  it('aceita senha com exatamente 6 caracteres', () => {
    expect(messagesFor({ email: 'dio@example.com', password: '123456' })).toEqual([])
  })

  it('reporta os dois campos quando ambos são inválidos', () => {
    expect(messagesFor({ email: 'x', password: '' })).toHaveLength(2)
  })
})
