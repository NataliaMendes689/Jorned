import { IconButton } from '@chakra-ui/react'
import { useTheme } from 'next-themes'

/** Toggles between light and dark mode; the label always names the mode it switches to. */
export const ColorModeButton = () => {
  const { resolvedTheme, setTheme } = useTheme()
  const isDark = resolvedTheme === 'dark'
  const label = isDark ? 'Ativar tema claro' : 'Ativar tema escuro'

  return (
    <IconButton
      aria-label={label}
      title={label}
      variant="ghost"
      color="white"
      _hover={{ bg: 'whiteAlpha.300' }}
      onClick={() => setTheme(isDark ? 'light' : 'dark')}
    >
      <span aria-hidden="true">{isDark ? '☀' : '☾'}</span>
    </IconButton>
  )
}
