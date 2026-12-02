import { Button as ChakraButton } from '@chakra-ui/react'
import type { MouseEventHandler, ReactNode } from 'react'

export interface ButtonProps {
  children: ReactNode
  onClick?: MouseEventHandler<HTMLButtonElement>
  type?: 'button' | 'submit'
  loading?: boolean
  loadingText?: string
  variant?: 'solid' | 'outline'
}

/** App button: defaults to type="button" so it never submits a form by accident. */
export const Button = ({
  children,
  onClick,
  type = 'button',
  loading = false,
  loadingText,
  variant = 'solid',
}: ButtonProps) => (
  <ChakraButton
    type={type}
    onClick={onClick}
    loading={loading}
    loadingText={loadingText}
    variant={variant}
    colorPalette="purple"
    width="100%"
  >
    {children}
  </ChakraButton>
)
