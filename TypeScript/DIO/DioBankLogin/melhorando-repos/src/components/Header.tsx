import { Flex, Heading, Link, Spacer } from '@chakra-ui/react'
import { Link as RouterLink } from 'react-router'
import { useAuth } from '../features/auth/AuthContext'
import { Button } from './Button'
import { ColorModeButton } from './ui/ColorModeButton'

export const Header = () => {
  const { state, logout } = useAuth()

  return (
    <Flex
      as="header"
      align="center"
      gap="3"
      paddingX="6"
      paddingY="4"
      bg="purple.700"
      color="white"
    >
      <Heading as="h1" size="lg">
        <Link asChild color="white" _hover={{ textDecoration: 'none' }}>
          <RouterLink to="/">Dio Bank</RouterLink>
        </Link>
      </Heading>
      <Spacer />
      {state.status === 'authenticated' && (
        <Flex align="center" gap="4">
          <Link asChild color="white" fontWeight="semibold">
            <RouterLink to="/perfil">Minha conta</RouterLink>
          </Link>
          <Flex width="24">
            <Button variant="outline" onClick={logout}>
              Sair
            </Button>
          </Flex>
        </Flex>
      )}
      <ColorModeButton />
    </Flex>
  )
}
