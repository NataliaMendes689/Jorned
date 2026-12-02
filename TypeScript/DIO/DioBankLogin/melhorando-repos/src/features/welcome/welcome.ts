/** Builds the welcome message. Pure, so it is unit-tested without rendering anything. */
export const welcomeMessage = (name?: string): string => {
  const trimmed = name?.trim()
  return trimmed ? `Bem-vinda ao Dio Bank, ${trimmed}!` : 'Bem-vinda ao Dio Bank!'
}

export type Notify = (options: { title: string; type: 'success' }) => void

/** Shows the welcome message through any notifier (a toast in the app, a spy in tests). */
export const notifyWelcome = (notify: Notify, name?: string): void => {
  notify({ title: welcomeMessage(name), type: 'success' })
}
