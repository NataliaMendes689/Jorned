import { Heading, Link, Stack, Text } from '@chakra-ui/react'
import { Link as RouterLink } from 'react-router'

export const NotFoundPage = () => (
  <Stack gap="3" textAlign="center">
    <Heading as="h2" size="2xl">
      Página não encontrada
    </Heading>
    <Text>O endereço acessado não existe no Dio Bank.</Text>
    <Link asChild colorPalette="purple" justifyContent="center">
      <RouterLink to="/">Voltar para o início</RouterLink>
    </Link>
  </Stack>
)
