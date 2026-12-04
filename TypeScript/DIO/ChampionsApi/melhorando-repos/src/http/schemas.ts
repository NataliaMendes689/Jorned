import { z } from 'zod';
import { POSITIONS } from '../models/player.js';
import { STATISTIC_KEYS } from '../models/statistics.js';

const objectError = (issue: z.core.$ZodRawIssue) =>
  issue.code === 'unrecognized_keys'
    ? `campos não permitidos: ${issue.keys.join(', ')}`
    : 'o corpo precisa ser um objeto JSON';

const text = (field: string, max: number) =>
  z
    .string({ error: `${field} é obrigatório` })
    .trim()
    .min(2, `${field} precisa de pelo menos 2 caracteres`)
    .max(max, `${field} pode ter no máximo ${max} caracteres`);

const stat = (key: string) =>
  z
    .number({ error: `${key} precisa ser um número` })
    .int(`${key} precisa ser inteiro`)
    .min(0, `${key} vai de 0 a 99`)
    .max(99, `${key} vai de 0 a 99`);

const statShape = Object.fromEntries(STATISTIC_KEYS.map((key) => [key, stat(key)])) as Record<
  (typeof STATISTIC_KEYS)[number],
  ReturnType<typeof stat>
>;

export const statisticsSchema = z.strictObject(statShape, { error: objectError });

export const statisticsPatchSchema = z
  .strictObject(statShape, { error: objectError })
  .partial()
  .refine((value) => Object.keys(value).length > 0, {
    error: `informe ao menos um atributo: ${STATISTIC_KEYS.join(', ')}`,
  });

export const createPlayerSchema = z.strictObject(
  {
    name: text('name', 80),
    clubId: z
      .number({ error: 'clubId é obrigatório e numérico' })
      .int('clubId precisa ser inteiro')
      .positive('clubId precisa ser positivo'),
    nationality: text('nationality', 60),
    position: z.enum(POSITIONS, { error: `position deve ser um de: ${POSITIONS.join(', ')}` }),
    statistics: z.strictObject(statShape, {
      error: (issue) =>
        issue.code === 'unrecognized_keys'
          ? `statistics não aceita: ${issue.keys.join(', ')}`
          : `statistics é obrigatório, com ${STATISTIC_KEYS.join(', ')}`,
    }),
  },
  { error: objectError },
);

export const createClubSchema = z.strictObject(
  { name: text('name', 80), city: text('city', 60), country: text('country', 60) },
  { error: objectError },
);

export const idParamsSchema = z.object({
  id: z.coerce
    .number({ error: 'id precisa ser um número' })
    .int('id precisa ser um inteiro positivo')
    .positive('id precisa ser um inteiro positivo'),
});

const pagination = {
  page: z.coerce
    .number({ error: 'page precisa ser um número' })
    .int('page precisa ser inteiro')
    .min(1, 'page começa em 1')
    .default(1),
  limit: z.coerce
    .number({ error: 'limit precisa ser um número' })
    .int('limit precisa ser inteiro')
    .min(1, 'limit vai de 1 a 100')
    .max(100, 'limit vai de 1 a 100')
    .default(20),
};

export const paginationSchema = z.object(pagination);

export const playerQuerySchema = z.object({
  ...pagination,
  club: z.coerce
    .number({ error: 'club precisa ser o id do clube' })
    .int('club precisa ser o id do clube')
    .positive('club precisa ser o id do clube')
    .optional(),
  position: z
    .enum(POSITIONS, { error: `position deve ser um de: ${POSITIONS.join(', ')}` })
    .optional(),
  nationality: z.string().trim().min(1, 'nationality não pode ser vazio').optional(),
});
