import { Card } from '@chakra-ui/react'
import { LoginForm } from '../features/auth/LoginForm'

/** The only element the home page renders: a card that owns the whole login form. */
export const LoginCard = () => (
  <Card.Root>
    <Card.Header>
      <Card.Title as="h2">Faça o login</Card.Title>
      <Card.Description>Use a conta de demonstração dio@example.com.</Card.Description>
    </Card.Header>
    <Card.Body>
      <LoginForm />
    </Card.Body>
  </Card.Root>
)
