const brl = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

/** Formats an amount kept in integer cents, so balances never go through floating point. */
export const formatCents = (cents: number): string => {
  if (!Number.isSafeInteger(cents)) {
    throw new RangeError('O valor precisa ser um número inteiro de centavos.')
  }
  return brl.format(cents / 100)
}
