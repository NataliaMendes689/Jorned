import type { FastifyInstance } from 'fastify';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { buildApp } from '../src/http/app.js';
import { makeService, VALID_CNPJ, VALID_CPF } from './fixtures.js';

let app: FastifyInstance;

beforeEach(async () => {
  app = await buildApp(makeService());
});

afterEach(async () => {
  await app.close();
});

const open = async (payload: Record<string, unknown>): Promise<string> => {
  const response = await app.inject({ method: 'POST', url: '/accounts', payload });
  return response.json<{ id: string }>().id;
};

const post = (url: string, payload: Record<string, unknown>) =>
  app.inject({ method: 'POST', url, payload });

describe('HTTP /accounts', () => {
  it('POST /accounts cria conta com 201, Location e documento formatado', async () => {
    const response = await post('/accounts', {
      type: 'people',
      name: 'Ana',
      document: '52998224725',
    });
    expect(response.statusCode).toBe(201);
    const body = response.json<{ id: string; document: string; balance: string }>();
    expect(response.headers.location).toBe(`/accounts/${body.id}`);
    expect(body).toMatchObject({ document: VALID_CPF, balance: '0.00', status: 'active' });
  });

  it('validação zod responde 400 problem+json com lista de erros', async () => {
    const response = await post('/accounts', { type: 'people', name: 'A' });
    expect(response.statusCode).toBe(400);
    expect(response.headers['content-type']).toContain('application/problem+json');
    const problem = response.json<{ type: string; status: number; errors: { path: string }[] }>();
    expect(problem.status).toBe(400);
    expect(problem.type).toContain('validation-error');
    expect(problem.errors.map((e) => e.path)).toEqual(expect.arrayContaining(['name', 'document']));
  });

  it('CNPJ inválido responde 422', async () => {
    const response = await post('/accounts', {
      type: 'company',
      name: 'Empresa',
      document: '11222333000180',
    });
    expect(response.statusCode).toBe(422);
    expect(response.json<{ type: string }>().type).toContain('invalid-document');
  });

  it('depósito, saque e extrato', async () => {
    const id = await open({ type: 'people', name: 'Ana', document: VALID_CPF });
    expect((await post(`/accounts/${id}/deposits`, { amount: '100.00' })).json()).toMatchObject({
      balance: '100.00',
    });
    expect((await post(`/accounts/${id}/withdrawals`, { amount: '100' })).json()).toMatchObject({
      balance: '0.00',
    });
    const statement = await app.inject({ method: 'GET', url: `/accounts/${id}/statement` });
    expect(statement.statusCode).toBe(200);
    const entries = statement.json<{ entries: { kind: string; balanceAfter: string }[] }>().entries;
    expect(entries.map((e) => e.kind)).toEqual(['DEPOSIT', 'WITHDRAWAL']);
  });

  it('valor em número ou com 3 casas é rejeitado com 400', async () => {
    const id = await open({ type: 'bonus', name: 'Bruno' });
    expect((await post(`/accounts/${id}/deposits`, { amount: 10 })).statusCode).toBe(400);
    expect((await post(`/accounts/${id}/deposits`, { amount: '1.005' })).statusCode).toBe(400);
  });

  it('valor zero responde 422', async () => {
    const id = await open({ type: 'bonus', name: 'Bruno' });
    expect((await post(`/accounts/${id}/deposits`, { amount: '0' })).statusCode).toBe(422);
  });

  it('saldo insuficiente responde 422 insufficient-funds', async () => {
    const id = await open({ type: 'bonus', name: 'Bruno' });
    const response = await post(`/accounts/${id}/withdrawals`, { amount: '1.00' });
    expect(response.statusCode).toBe(422);
    expect(response.json<{ type: string; instance: string }>()).toMatchObject({
      type: 'https://dio-bank.example/problems/insufficient-funds',
      instance: `/accounts/${id}/withdrawals`,
    });
  });

  it('conta bônus: depósito de 100 resulta em 110', async () => {
    const id = await open({ type: 'bonus', name: 'Bruno' });
    const response = await post(`/accounts/${id}/deposits`, { amount: '100' });
    expect(response.json()).toMatchObject({ balance: '110.00', bonusPerDeposit: '10.00' });
  });

  it('empréstimo em conta empresa e 422 em conta pessoa', async () => {
    const company = await open({ type: 'company', name: 'Empresa', document: VALID_CNPJ });
    const person = await open({ type: 'people', name: 'Ana', document: VALID_CPF });
    expect((await post(`/accounts/${company}/loans`, { amount: '500' })).json()).toMatchObject({
      balance: '500.00',
      loaned: '500.00',
      availableCredit: '9500.00',
    });
    expect((await post(`/accounts/${person}/loans`, { amount: '1' })).statusCode).toBe(422);
  });

  it('conta bloqueada responde 409 em saque e empréstimo', async () => {
    const id = await open({ type: 'company', name: 'Empresa', document: VALID_CNPJ });
    const patch = await app.inject({
      method: 'PATCH',
      url: `/accounts/${id}/status`,
      payload: { status: 'blocked' },
    });
    expect(patch.json()).toMatchObject({ status: 'blocked' });
    expect((await post(`/accounts/${id}/loans`, { amount: '1' })).statusCode).toBe(409);
    expect((await post(`/accounts/${id}/withdrawals`, { amount: '1' })).statusCode).toBe(409);
  });

  it('transferência entre contas', async () => {
    const a = await open({ type: 'people', name: 'Ana', document: VALID_CPF });
    const b = await open({ type: 'bonus', name: 'Bruno' });
    await post(`/accounts/${a}/deposits`, { amount: '50' });
    const response = await post(`/accounts/${a}/transfers`, { targetAccountId: b, amount: '20' });
    expect(response.json()).toMatchObject({ balance: '30.00' });
    const target = await app.inject({ method: 'GET', url: `/accounts/${b}` });
    expect(target.json()).toMatchObject({ balance: '20.00' });
  });

  it('conta inexistente responde 404 e id inválido responde 400', async () => {
    const missing = await app.inject({
      method: 'GET',
      url: '/accounts/00000000-0000-4000-8000-999999999999',
    });
    expect(missing.statusCode).toBe(404);
    expect(missing.json<{ title: string }>().title).toBe('Recurso não encontrado');
    expect((await app.inject({ method: 'GET', url: '/accounts/abc' })).statusCode).toBe(400);
  });

  it('rota desconhecida e JSON malformado respondem problem+json', async () => {
    const unknown = await app.inject({ method: 'GET', url: '/nada' });
    expect(unknown.statusCode).toBe(404);
    expect(unknown.headers['content-type']).toContain('application/problem+json');
    const malformed = await app.inject({
      method: 'POST',
      url: '/accounts',
      headers: { 'content-type': 'application/json' },
      payload: '{',
    });
    expect(malformed.statusCode).toBe(400);
    expect(malformed.headers['content-type']).toContain('application/problem+json');
  });

  it('expõe OpenAPI com as rotas REST e health check', async () => {
    const spec = (await app.inject({ method: 'GET', url: '/openapi.json' })).json<{
      openapi: string;
      paths: Record<string, unknown>;
    }>();
    expect(spec.openapi).toMatch(/^3\./);
    expect(Object.keys(spec.paths)).toEqual(
      expect.arrayContaining([
        '/accounts',
        '/accounts/{id}/deposits',
        '/accounts/{id}/withdrawals',
        '/accounts/{id}/loans',
        '/accounts/{id}/statement',
      ]),
    );
    expect((await app.inject({ method: 'GET', url: '/health' })).json()).toEqual({ status: 'ok' });
    expect((await app.inject({ method: 'GET', url: '/docs' })).statusCode).toBeLessThan(400);
  });
});
