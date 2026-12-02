import { z } from 'zod';

export const createUserSchema = z.strictObject(
  {
    name: z
      .string({ error: 'name é obrigatório' })
      .trim()
      .min(2, 'name precisa de pelo menos 2 caracteres')
      .max(80, 'name pode ter no máximo 80 caracteres'),
    email: z
      .string({ error: 'email é obrigatório' })
      .trim()
      .min(1, 'email é obrigatório')
      .pipe(z.email('email inválido').max(254, 'email pode ter no máximo 254 caracteres')),
  },
  {
    error: (issue) =>
      issue.code === 'unrecognized_keys'
        ? `campos não permitidos: ${issue.keys.join(', ')}`
        : 'o corpo precisa ser um objeto JSON',
  },
);

export const userParamsSchema = z.object({ id: z.uuid('id precisa ser um UUID') });

export type CreateUserBody = z.infer<typeof createUserSchema>;
