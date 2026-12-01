import { Card, Stat } from '@chakra-ui/react'
import { formatCents } from '../features/account/money'
import { useAuth } from '../features/auth/AuthContext'

export const AccountPage = () => {
  const { state } = useAuth()
  if (state.status !== 'authenticated') {
    return null
  }

  return (
    <Card.Root>
      <Card.Header>
        <Card.Title as="h2">Olá, {state.user.name}</Card.Title>
        <Card.Description>{state.user.email}</Card.Description>
      </Card.Header>
      <Card.Body>
        <Stat.Root>
          <Stat.Label>Saldo disponível</Stat.Label>
          <Stat.ValueText>{formatCents(state.user.balanceInCents)}</Stat.ValueText>
          <Stat.HelpText>Valor fictício de demonstração</Stat.HelpText>
        </Stat.Root>
      </Card.Body>
    </Card.Root>
  )
}
