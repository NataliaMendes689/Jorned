import { z } from 'zod'

/** Validation rules for the login form, with messages shown to the user. */
export const credentialsSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, 'Informe o seu e-mail.')
    .pipe(z.email('Informe um e-mail válido.')),
  password: z.string().min(6, 'A senha precisa ter ao menos 6 caracteres.'),
})

export type Credentials = z.infer<typeof credentialsSchema>
