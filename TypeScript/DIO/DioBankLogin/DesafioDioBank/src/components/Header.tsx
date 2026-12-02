import { Box, Button, Center, Flex, Spacer, Text } from '@chakra-ui/react'
import { useContext } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { AppContext } from './AppContext'

export const Header  = () => {
  const { isLoggedIn, signOut } = useContext(AppContext)
  const navigate = useNavigate()

  const logout = () => {
    signOut()
    navigate('/')
  }

  return(
    <Flex backgroundColor='orange' padding='5px' alignItems='center'>
      <Box>
        <Center>
          <Text fontSize='3xl'>Dio Bank</Text>
        </Center>
      </Box>
      {
        isLoggedIn && (
          <>
            <Spacer />
            <Link to='/infoconta'>
              <Text marginRight='4' fontWeight='bold'>Minha conta</Text>
            </Link>
            <Button
              onClick={() => logout()}
            >
              Sair
            </Button>
          </>
        )
      }
    </Flex>

  )
}
