import { Field, Input, Stack, Text } from '@chakra-ui/react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { useNavigate } from 'react-router'
import { Button } from '../../components/Button'
import { toaster } from '../../components/ui/toaster'
import { notifyWelcome } from '../welcome/welcome'
import { useAuth } from './AuthContext'
import { credentialsSchema, type Credentials } from './credentials'

export const LoginForm = () => {
  const { state, login } = useAuth()
  const navigate = useNavigate()
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<Credentials>({
    resolver: zodResolver(credentialsSchema),
    defaultValues: { email: '', password: '' },
  })

  const onSubmit = async (credentials: Credentials) => {
    const result = await login(credentials)
    if (result.ok) {
      notifyWelcome((options) => toaster.create(options), result.user.name)
      await navigate('/conta')
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate aria-label="Login">
      <Stack gap="4">
        <Field.Root invalid={Boolean(errors.email)} required>
          <Field.Label>E-mail</Field.Label>
          <Input type="email" autoComplete="email" {...register('email')} />
          <Field.ErrorText>{errors.email?.message}</Field.ErrorText>
        </Field.Root>

        <Field.Root invalid={Boolean(errors.password)} required>
          <Field.Label>Senha</Field.Label>
          <Input type="password" autoComplete="current-password" {...register('password')} />
          <Field.ErrorText>{errors.password?.message}</Field.ErrorText>
        </Field.Root>

        {state.status === 'error' && (
          <Text role="alert" color="fg.error">
            {state.error}
          </Text>
        )}

        <Button type="submit" loading={isSubmitting} loadingText="Entrando...">
          Entrar
        </Button>
      </Stack>
    </form>
  )
}
