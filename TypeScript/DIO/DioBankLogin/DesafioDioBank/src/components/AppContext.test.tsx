import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useContext } from 'react'
import { MemoryRouter } from 'react-router-dom'
import { ChakraProvider } from '@chakra-ui/react'
import MainRoutes from '../routes'
import { AppContext, AppContextProvider } from './AppContext'

const usuario = { name: 'Nathaly Souza', email: 'nath@dio.bank' }

const Sonda = () => {
    const { user, isLoggedIn, signIn, signOut } = useContext(AppContext)
    return (
        <>
            <p>{isLoggedIn ? `logado:${user?.email}` : 'anonimo'}</p>
            <button onClick={() => signIn(usuario)}>entrar</button>
            <button onClick={signOut}>sair</button>
        </>
    )
}

const renderizar = (ui: JSX.Element, rota = '/') => render(
    <MemoryRouter initialEntries={[rota]}>
        <AppContextProvider>
            <ChakraProvider>{ui}</ChakraProvider>
        </AppContextProvider>
    </MemoryRouter>
)

describe('AppContext', () => {
    beforeEach(() => localStorage.clear())

    it('Deve começar deslogado quando não há nada no localStorage', () => {
        renderizar(<Sonda />)
        expect(screen.getByText('anonimo')).toBeInTheDocument()
    })

    it('Deve restaurar o usuário salvo no localStorage', () => {
        localStorage.setItem('diobank', JSON.stringify({ login: true, user: usuario }))
        renderizar(<Sonda />)
        expect(screen.getByText('logado:nath@dio.bank')).toBeInTheDocument()
    })

    it('Deve salvar o usuário ao entrar e limpar ao sair', () => {
        renderizar(<Sonda />)
        userEvent.click(screen.getByText('entrar'))
        expect(JSON.parse(localStorage.getItem('diobank') as string)).toEqual({ login: true, user: usuario })
        userEvent.click(screen.getByText('sair'))
        expect(JSON.parse(localStorage.getItem('diobank') as string)).toEqual({ login: false })
        expect(screen.getByText('anonimo')).toBeInTheDocument()
    })
})

describe('rotas protegidas', () => {
    beforeEach(() => localStorage.clear())

    it('Deve mostrar o login ao acessar /infoconta sem estar logado', () => {
        renderizar(<MainRoutes />, '/infoconta')
        expect(screen.getByText('Faça o login')).toBeInTheDocument()
        expect(screen.queryByText('Informações da conta')).not.toBeInTheDocument()
    })

    it('Deve mostrar nome e email em /infoconta quando logado', () => {
        localStorage.setItem('diobank', JSON.stringify({ login: true, user: usuario }))
        renderizar(<MainRoutes />, '/infoconta')
        expect(screen.getByText('Informações da conta')).toBeInTheDocument()
        expect(screen.getByText('Nathaly Souza')).toBeInTheDocument()
        expect(screen.getByText('nath@dio.bank')).toBeInTheDocument()
    })
})
