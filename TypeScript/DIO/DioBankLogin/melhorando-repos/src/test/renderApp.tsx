import { render } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { ReactNode } from 'react'
import { MemoryRouter } from 'react-router'
import { App } from '../app/App'
import { AppProviders } from '../app/AppProviders'
import { createDemoAuthService, type AuthService } from '../features/auth/authService'
import { memorySessionStore, type SessionStore } from '../features/auth/session'

interface Options {
  route?: string
  authService?: AuthService
  session?: SessionStore
}

/** Renders any UI inside the real providers, with a fast auth service by default. */
export const renderWithProviders = (
  ui: ReactNode,
  {
    route = '/',
    authService = createDemoAuthService(0),
    session = memorySessionStore(),
  }: Options = {},
) => ({
  user: userEvent.setup(),
  ...render(
    <MemoryRouter initialEntries={[route]}>
      <AppProviders authService={authService} session={session}>
        {ui}
      </AppProviders>
    </MemoryRouter>,
  ),
})

export const renderApp = (options: Options = {}) => renderWithProviders(<App />, options)
