import { User, UserService } from "./UserService";

describe('UserService', () => {
    let mockDb: User[]
    let userService: UserService

    beforeEach(() => {
        mockDb = [{ name: 'Joana', email: 'joana@dio.com' }]
        userService = new UserService(mockDb)
        jest.spyOn(global.console, 'log').mockImplementation(() => undefined)
    })

    afterEach(() => {
        jest.restoreAllMocks()
    })

    it('Deve adicionar um novo usuário', () => {
        userService.createUser('nath', 'nath@test.com');
        expect(console.log).toHaveBeenCalledWith('DB atualizado', mockDb)
        expect(mockDb).toContainEqual({ name: 'nath', email: 'nath@test.com' })
    })

    it('Deve listar todos os usuários', () => {
        expect(userService.getAllUsers()).toEqual([{ name: 'Joana', email: 'joana@dio.com' }])
    })

    it('Deve deletar um usuário pelo email', () => {
        const deleted = userService.deleteUser('joana@dio.com')
        expect(deleted).toBe(true)
        expect(mockDb).toHaveLength(0)
        expect(console.log).toHaveBeenCalledWith('DB atualizado', mockDb)
    })

    it('Não deve alterar o banco ao deletar um email inexistente', () => {
        const deleted = userService.deleteUser('ninguem@dio.com')
        expect(deleted).toBe(false)
        expect(mockDb).toHaveLength(1)
        expect(console.log).not.toHaveBeenCalled()
    })
})
