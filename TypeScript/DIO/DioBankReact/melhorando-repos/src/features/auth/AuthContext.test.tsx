import { render } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { useAuth } from './AuthContext'

const Consumer = () => {
  useAuth()
  return null
}

describe('useAuth', () => {
  it('avisa com uma mensagem clara quando usado fora do provider', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    expect(() => render(<Consumer />)).toThrow(
      'useAuth precisa ser usado dentro de <AuthProvider>.',
    )
  })
})
