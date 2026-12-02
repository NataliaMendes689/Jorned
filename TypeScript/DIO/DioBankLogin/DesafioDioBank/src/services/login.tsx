import { api } from "../api"

export interface IUser {
    name: string
    email: string
}

export const login = async (email: string, password: string): Promise<IUser | null> => {
    const data: any = await api

    if(email !== data.email || password !== data.password) {
        return null
    }

    return { name: data.name, email: data.email }
}
