import { ChakraProvider } from '@chakra-ui/react'
import { fireEvent, render, screen } from '@testing-library/react'
import App from '../App'
import { Button } from './Button'
import { Card } from './Card'

describe('Card', () => {
  const mockAlert = jest.fn()
  window.alert = mockAlert

  beforeEach(() => mockAlert.mockClear())

  it('Deve renderizar o formulário de login dentro do Card', () => {
    render(<ChakraProvider><Card /></ChakraProvider>)

    expect(screen.getByText('Faça o login')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('email')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('password')).toHaveAttribute('type', 'password')
  })

  it('Deve exibir a mensagem de boas vindas ao clicar no botão', () => {
    render(<ChakraProvider><Card /></ChakraProvider>)

    fireEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(mockAlert).toHaveBeenCalledWith('Bem vinda ao Dio Bank!')
  })
})

describe('Button', () => {
  it('Deve chamar o onClick recebido por props', () => {
    const onClick = jest.fn()
    render(<ChakraProvider><Button onClick={onClick}>Clique</Button></ChakraProvider>)

    fireEvent.click(screen.getByRole('button', { name: 'Clique' }))

    expect(onClick).toHaveBeenCalledTimes(1)
  })
})

describe('App', () => {
  it('Deve renderizar o Header com o título da aplicação e o Card', () => {
    render(<App />)

    expect(screen.getByRole('heading', { name: 'Dio Bank' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Entrar' })).toBeInTheDocument()
  })
})
