import { describe, expect, it } from 'vitest'
import { formatCents } from './money'

const normalize = (text: string) => text.replace(/\s/g, ' ')

describe('formatCents', () => {
  it('formata centavos em reais no padrão brasileiro', () => {
    expect(normalize(formatCents(250075))).toBe('R$ 2.500,75')
  })

  it('formata zero e valores negativos', () => {
    expect(normalize(formatCents(0))).toBe('R$ 0,00')
    expect(normalize(formatCents(-150))).toBe('-R$ 1,50')
  })

  it('recusa valores fracionados para não esconder erros de ponto flutuante', () => {
    expect(() => formatCents(10.5)).toThrow(RangeError)
  })
})
