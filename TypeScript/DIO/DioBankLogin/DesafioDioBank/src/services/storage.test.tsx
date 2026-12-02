import { changeLocalStorage, createLocalStorage, getAllLocalStorage } from "./storage"

const dioBank = {
    login: false
}

describe('storage', () => {
    const mockSetItem = jest.spyOn(Storage.prototype, 'setItem')
    it('Deve retornar o objeto no localStorage com a chave diobank', () => {
        const mockGetItem = jest.spyOn(Storage.prototype, 'getItem')
        getAllLocalStorage()
        expect(mockGetItem).toHaveBeenCalledWith('diobank')
    })

    it('Deve criar o objeto no localStorage', () => {
        createLocalStorage()
        expect(mockSetItem).toHaveBeenCalledWith('diobank', JSON.stringify(dioBank))
    })

    it('Deve alterar o valor do objeto no localStorage', () => {
        changeLocalStorage(dioBank)
        expect(mockSetItem).toHaveBeenCalledWith('diobank', JSON.stringify(dioBank))
    })
})
describe('storage com usuário', () => {
    // O CRA usa resetMocks: os spies acima continuam no Storage.prototype, mas sem implementação.
    beforeEach(() => {
        jest.restoreAllMocks()
        localStorage.clear()
    })

    it('Deve guardar e recuperar o usuário logado', () => {
        const dados = { login: true, user: { name: 'Nathaly Souza', email: 'nath@dio.bank' } }
        changeLocalStorage(dados)
        expect(JSON.parse(getAllLocalStorage() as string)).toEqual(dados)
    })
})
