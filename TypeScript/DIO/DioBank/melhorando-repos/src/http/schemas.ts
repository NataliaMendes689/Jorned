import { z } from 'zod';

const amount = z
  .string()
  .regex(/^\d+(\.\d{1,2})?$/, 'Use texto decimal com até 2 casas, ex.: "100.00".')
  .describe('Valor em reais como texto decimal');

const name = z.string().trim().min(2).max(100);

export const openAccountBody = z.discriminatedUnion('type', [
  z.object({ type: z.literal('people'), name, document: z.string().min(11).describe('CPF') }),
  z.object({ type: z.literal('company'), name, document: z.string().min(14).describe('CNPJ') }),
  z.object({ type: z.literal('bonus'), name }),
]);

export const amountBody = z.object({ amount });

export const transferBody = z.object({ targetAccountId: z.uuid(), amount });

export const statusBody = z.object({ status: z.enum(['active', 'blocked']) });

export const accountParams = z.object({ id: z.uuid() });

const money = { type: 'string', example: '100.00' } as const;

export const accountResponse = {
  type: 'object',
  properties: {
    id: { type: 'string', format: 'uuid' },
    type: { type: 'string', enum: ['people', 'company', 'bonus'] },
    name: { type: 'string' },
    accountNumber: { type: 'integer' },
    status: { type: 'string', enum: ['active', 'blocked'] },
    balance: money,
    document: { type: 'string' },
    loaned: money,
    availableCredit: money,
  },
} as const;

export const statementResponse = {
  type: 'object',
  properties: {
    account: accountResponse,
    entries: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          kind: {
            type: 'string',
            enum: ['DEPOSIT', 'BONUS', 'WITHDRAWAL', 'LOAN', 'TRANSFER_IN', 'TRANSFER_OUT'],
          },
          amount: money,
          balanceAfter: money,
          occurredAt: { type: 'string', format: 'date-time' },
        },
      },
    },
  },
} as const;

export const problemResponse = {
  type: 'object',
  properties: {
    type: { type: 'string' },
    title: { type: 'string' },
    status: { type: 'integer' },
    detail: { type: 'string' },
    instance: { type: 'string' },
    errors: { type: 'array', items: { type: 'object' } },
  },
} as const;

/** JSON Schema para a documentação OpenAPI, gerado a partir do schema zod. */
export const toDoc = (schema: z.ZodType): Record<string, unknown> => {
  const { $schema: _ignored, ...rest } = z.toJSONSchema(schema, { io: 'input' }) as Record<
    string,
    unknown
  >;
  return rest;
};
