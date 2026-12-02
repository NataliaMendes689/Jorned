import { createContext, useState } from "react"
import { IUser } from "../services/login"
import { changeLocalStorage, getAllLocalStorage, IDIoBank } from "../services/storage"

interface IAppContext {
    user: IUser | null,
    isLoggedIn: boolean,
    signIn: (user: IUser) => void,
    signOut: () => void
}

export const AppContext = createContext({} as IAppContext)

// Lê o localStorage antes do primeiro render: se já existe um usuário logado,
// a tela de login nem chega a aparecer.
const lerSessao = (): IDIoBank => {
    const storage = getAllLocalStorage()
    return storage ? JSON.parse(storage) : { login: false }
}

export const AppContextProvider = ({ children }: any) => {
    const [ sessao, setSessao ] = useState<IDIoBank>(lerSessao)

    const signIn = (user: IUser) => {
      const nova = { login: true, user }
      changeLocalStorage(nova)
      setSessao(nova)
    }

    const signOut = () => {
      const nova = { login: false }
      changeLocalStorage(nova)
      setSessao(nova)
    }

    const isLoggedIn = sessao.login && Boolean(sessao.user)

    return (
      <AppContext.Provider value={{ user: sessao.user ?? null, isLoggedIn, signIn, signOut }}>
        { children }
      </AppContext.Provider>
    )
}
