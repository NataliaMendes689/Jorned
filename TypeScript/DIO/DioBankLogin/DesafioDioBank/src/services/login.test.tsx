import { login } from "./login"

describe('login', () => {

    const mockEmail = 'nath@dio.bank'
    const mockPassword = '123456'

    it('Deve retornar os dados do usuário quando email e senha forem válidos', async() => {
        const response = await login(mockEmail, mockPassword)
        expect(response).toEqual({ name: 'Nathaly Souza', email: mockEmail })
    })

    it('Deve retornar null caso o email seja inválido', async() => {
        const response = await login('email@invalido.com', mockPassword)
        expect(response).toBeNull()
    })

    it('Deve retornar null caso a senha seja inválida', async() => {
        const response = await login(mockEmail, 'senha-errada')
        expect(response).toBeNull()
    })

    it('Deve retornar null caso a senha esteja vazia', async() => {
        const response = await login(mockEmail, '')
        expect(response).toBeNull()
    })
})
