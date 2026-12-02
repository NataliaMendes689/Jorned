import { ChakraProvider, defaultSystem } from '@chakra-ui/react'
import { ThemeProvider } from 'next-themes'
import type { ReactNode } from 'react'
import { Toaster } from '../components/ui/toaster'
import { AuthProvider } from '../features/auth/AuthContext'
import { createDemoAuthService, type AuthService } from '../features/auth/authService'
import { createSessionStore, type SessionStore } from '../features/auth/session'

interface AppProvidersProps {
  children: ReactNode
  authService?: AuthService
  session?: SessionStore
}

const defaultSession = createSessionStore()

/** Composition root: design system, color mode, authentication and toasts. */
export const AppProviders = ({
  children,
  authService = createDemoAuthService(),
  session = defaultSession,
}: AppProvidersProps) => (
  <ChakraProvider value={defaultSystem}>
    <ThemeProvider attribute="class" disableTransitionOnChange>
      <AuthProvider service={authService} session={session}>
        {children}
        <Toaster />
      </AuthProvider>
    </ThemeProvider>
  </ChakraProvider>
)
