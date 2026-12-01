import { login } from './login'

describe('login', () => {
  const mockAlert = jest.fn()
  window.alert = mockAlert

  beforeEach(() => mockAlert.mockClear())

  it('Deve exibir um alert com boas vindas', () => {
    login()
    expect(mockAlert).toHaveBeenCalledWith('Bem vinda ao Dio Bank!')
  })

  it('Deve exibir o alert uma única vez por chamada', () => {
    login()
    expect(mockAlert).toHaveBeenCalledTimes(1)
  })
})
