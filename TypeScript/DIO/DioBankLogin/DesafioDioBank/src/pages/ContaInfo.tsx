import { Center, SimpleGrid, Text } from "@chakra-ui/react"
import { useContext } from "react"
import { Link } from "react-router-dom"
import { AppContext } from "../components/AppContext"
import CardInfo from "../components/CardInfo"

const ContaInfo = () => {
    const { user } = useContext(AppContext)

    return (
        <Center flexDirection='column' paddingTop={16} gap={6}>
            <Text fontSize='3xl' fontWeight='bold' color='white'>
                Informações da conta
            </Text>
            <SimpleGrid columns={2} spacing={8}>
                <CardInfo mainContent='Nome' content={user?.name ?? ''} />
                <CardInfo mainContent='Email' content={user?.email ?? ''} />
            </SimpleGrid>
            <Link to='/conta/1'>
                <Text fontSize='xl' color='white'>
                    Voltar para a conta
                </Text>
            </Link>
        </Center>
    )
}

export default ContaInfo
