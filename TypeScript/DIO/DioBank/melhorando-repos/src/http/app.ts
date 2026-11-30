import swagger from '@fastify/swagger';
import swaggerUi from '@fastify/swagger-ui';
import Fastify, { type FastifyInstance } from 'fastify';
import type { BankService } from '../application/bank-service.js';
import { BonusAccount, CompanyAccount, PeopleAccount, type Account } from '../domain/account.js';
import { problemHandler } from './problem.js';
import {
  accountParams,
  accountResponse,
  amountBody,
  openAccountBody,
  problemResponse,
  statementResponse,
  statusBody,
  toDoc,
  transferBody,
} from './schemas.js';

/** Representação pública da conta (valores monetários como texto decimal). */
export const toAccountDto = (account: Account): Record<string, unknown> => ({
  id: account.id,
  type: account.type,
  name: account.name,
  accountNumber: account.accountNumber,
  status: account.status,
  balance: account.balance.toString(),
  ...(account instanceof PeopleAccount ? { document: account.cpf.formatted() } : {}),
  ...(account instanceof CompanyAccount
    ? {
        document: account.cnpj.formatted(),
        loaned: account.loaned.toString(),
        availableCredit: account.availableCredit.toString(),
      }
    : {}),
  ...(account instanceof BonusAccount
    ? { bonusPerDeposit: account.bonusPolicy.bonusPerDeposit.toString() }
    : {}),
});

const errors = {
  400: problemResponse,
  404: problemResponse,
  409: problemResponse,
  422: problemResponse,
};

const operation = (summary: string, body?: Record<string, unknown>) => ({
  tags: ['accounts'],
  summary,
  params: toDoc(accountParams),
  ...(body ? { body } : {}),
  response: { 200: accountResponse, ...errors },
});

/** Monta a aplicação Fastify com rotas REST, OpenAPI e erros RFC 9457. */
export const buildApp = async (service: BankService): Promise<FastifyInstance> => {
  const app = Fastify({ logger: false });

  app.setValidatorCompiler(() => (data: unknown) => ({ value: data }));
  app.setSerializerCompiler(() => (data) => JSON.stringify(data));
  app.setErrorHandler(problemHandler);
  app.setNotFoundHandler((request, reply) =>
    problemHandler(
      Object.assign(new Error('Rota não encontrada.'), { statusCode: 404 }),
      request,
      reply,
    ),
  );

  await app.register(swagger, {
    openapi: {
      info: {
        title: 'Dio Bank API',
        version: '1.0.0',
        description: 'Banco simples em TypeScript.',
      },
      tags: [{ name: 'accounts' }],
    },
  });
  await app.register(swaggerUi, { routePrefix: '/docs' });

  app.get('/openapi.json', { schema: { hide: true } }, () => app.swagger());

  app.get('/health', { schema: { hide: true } }, () => ({ status: 'ok' }));

  app.post(
    '/accounts',
    {
      schema: {
        tags: ['accounts'],
        summary: 'Abre conta (people, company ou bonus)',
        body: toDoc(openAccountBody),
        response: { 201: accountResponse, ...errors },
      },
    },
    async (request, reply) => {
      const account = await service.openAccount(openAccountBody.parse(request.body));
      return reply
        .status(201)
        .header('location', `/accounts/${account.id}`)
        .send(toAccountDto(account));
    },
  );

  app.get('/accounts/:id', { schema: operation('Consulta conta') }, async (request) => {
    const { id } = accountParams.parse(request.params);
    return toAccountDto(await service.getAccount(id));
  });

  app.post(
    '/accounts/:id/deposits',
    { schema: operation('Depósito', toDoc(amountBody)) },
    async (request) => {
      const { id } = accountParams.parse(request.params);
      const { amount } = amountBody.parse(request.body);
      return toAccountDto(await service.deposit(id, amount));
    },
  );

  app.post(
    '/accounts/:id/withdrawals',
    { schema: operation('Saque', toDoc(amountBody)) },
    async (request) => {
      const { id } = accountParams.parse(request.params);
      const { amount } = amountBody.parse(request.body);
      return toAccountDto(await service.withdraw(id, amount));
    },
  );

  app.post(
    '/accounts/:id/loans',
    { schema: operation('Empréstimo (conta empresa)', toDoc(amountBody)) },
    async (request) => {
      const { id } = accountParams.parse(request.params);
      const { amount } = amountBody.parse(request.body);
      return toAccountDto(await service.loan(id, amount));
    },
  );

  app.post(
    '/accounts/:id/transfers',
    { schema: operation('Transferência', toDoc(transferBody)) },
    async (request) => {
      const { id } = accountParams.parse(request.params);
      const { targetAccountId, amount } = transferBody.parse(request.body);
      return toAccountDto(await service.transfer(id, targetAccountId, amount));
    },
  );

  app.patch(
    '/accounts/:id/status',
    { schema: operation('Bloqueia ou reativa a conta', toDoc(statusBody)) },
    async (request) => {
      const { id } = accountParams.parse(request.params);
      const { status } = statusBody.parse(request.body);
      return toAccountDto(await service.changeStatus(id, status));
    },
  );

  app.get(
    '/accounts/:id/statement',
    {
      schema: {
        tags: ['accounts'],
        summary: 'Extrato',
        params: toDoc(accountParams),
        response: { 200: statementResponse, ...errors },
      },
    },
    async (request) => {
      const { id } = accountParams.parse(request.params);
      const { account, entries } = await service.statement(id);
      return {
        account: toAccountDto(account),
        entries: entries.map((entry) => ({
          kind: entry.kind,
          amount: entry.amount.toString(),
          balanceAfter: entry.balanceAfter.toString(),
          occurredAt: entry.occurredAt.toISOString(),
        })),
      };
    },
  );

  return app;
};
