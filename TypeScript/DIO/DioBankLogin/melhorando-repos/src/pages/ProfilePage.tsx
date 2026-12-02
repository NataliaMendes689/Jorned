import { Card, DataList, Heading, Link, Stack } from '@chakra-ui/react'
import { Link as RouterLink } from 'react-router'
import { useAuth } from '../features/auth/AuthContext'

export const ProfilePage = () => {
  const { state } = useAuth()
  if (state.status !== 'authenticated') {
    return null
  }

  return (
    <Stack gap="6">
      <Heading as="h2" size="xl">
        Informações da conta
      </Heading>
      <Card.Root>
        <Card.Body>
          <DataList.Root orientation="horizontal">
            <DataList.Item>
              <DataList.ItemLabel>Nome</DataList.ItemLabel>
              <DataList.ItemValue>{state.user.name}</DataList.ItemValue>
            </DataList.Item>
            <DataList.Item>
              <DataList.ItemLabel>E-mail</DataList.ItemLabel>
              <DataList.ItemValue>{state.user.email}</DataList.ItemValue>
            </DataList.Item>
          </DataList.Root>
        </Card.Body>
      </Card.Root>
      <Link asChild>
        <RouterLink to="/conta">Voltar para a conta</RouterLink>
      </Link>
    </Stack>
  )
}
