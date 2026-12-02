import { Box, Center, Input } from "@chakra-ui/react";
import { useContext, useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { AppContext } from "../components/AppContext";
import { Card } from "../components/Card";
import DButton from "../components/DButton";
import { login } from "../services/login";

const Home = () => {
    const [ email, setEmail ] = useState<string>('')
    const [ password, setPassword ] = useState<string>('')
    const { isLoggedIn, signIn } = useContext(AppContext)
    const navigate = useNavigate()

    if(isLoggedIn) {
        return <Navigate to='/conta/1' replace />
    }

    const validateUser = async (email: string, password: string) => {
        const user = await login(email, password)

        if(!user){
            return alert('Email ou senha inválidos')
        }

        signIn(user)
        navigate('/conta/1')
    }

    return (
        <Box padding="25px">
            <Card>
                <Center>
                    <h1>Faça o login</h1>
                </Center>
                <Input placeholder="email" value={email} onChange={(event) => setEmail(event.target.value)} />
                <Input placeholder="password" type="password" value={password} onChange={(event) => setPassword(event.target.value)} />
                <Center>
                    <DButton
                        onClick={() => validateUser(email, password)}
                    />
                </Center>
            </Card>
        </Box>
    );
}

export default Home;
