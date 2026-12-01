import { ChakraProvider, defaultSystem } from '@chakra-ui/react'
import { ThemeProvider } from 'next-themes'
import type { ReactNode } from 'react'
import { Toaster } from '../components/ui/toaster'
import { AuthProvider } from '../features/auth/AuthContext'
import { createDemoAuthService, type AuthService } from '../features/auth/authService'

interface AppProvidersProps {
  children: ReactNode
  authService?: AuthService
}

/** Composition root: design system, color mode, authentication and toasts. */
export const AppProviders = ({
  children,
  authService = createDemoAuthService(),
}: AppProvidersProps) => (
  <ChakraProvider value={defaultSystem}>
    <ThemeProvider attribute="class" disableTransitionOnChange>
      <AuthProvider service={authService}>
        {children}
        <Toaster />
      </AuthProvider>
    </ThemeProvider>
  </ChakraProvider>
)
