import type { FastifyInstance } from 'fastify';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { Repository } from '../src/application/ports.js';
import type { Team } from '../src/domain/model.js';
import { buildApp } from '../src/http/app.js';
import {
  InMemoryRepository,
  seedRepositories,
} from '../src/infrastructure/in-memory-repository.js';

let app: FastifyInstance;

beforeEach(async () => {
  app = await buildApp();
});

afterEach(async () => {
  await app.close();
});

describe('leitura', () => {
  it('GET /health', async () => {
    const res = await app.inject('/health');
    expect(res.json()).toEqual({ status: 'ok' });
  });

  it('GET /teams pagina e busca', async () => {
    const res = await app.inject('/teams?limit=4&page=2');
    expect(res.statusCode).toBe(200);
    expect(res.json()).toMatchObject({ page: 2, limit: 4, total: 6 });
    expect(res.json<{ data: unknown[] }>().data).toHaveLength(2);
    const busca = await app.inject('/teams?search=falcao');
    expect(busca.json()).toMatchObject({ total: 1, data: [{ name: 'Falcão Azul F1' }] });
  });

  it('GET /drivers filtra por equipe', async () => {
    const res = await app.inject('/drivers?teamId=1');
    expect(res.json()).toMatchObject({ total: 2, page: 1, limit: 10 });
  });

  it('GET /drivers/:id e /teams/:id', async () => {
    expect((await app.inject('/drivers/2')).json()).toEqual({
      id: 2,
      name: 'Caio Ventura',
      teamId: 2,
      carNumber: 21,
    });
    expect((await app.inject('/teams/6')).json()).toMatchObject({ name: 'Maré Alta Racing' });
  });

  it('404 em Problem Details para id inexistente e rota desconhecida', async () => {
    const res = await app.inject('/drivers/99');
    expect(res.statusCode).toBe(404);
    expect(res.headers['content-type']).toMatch(/application\/problem\+json/);
    expect(res.json()).toMatchObject({
      title: 'Recurso não encontrado',
      detail: 'Piloto 99 não existe.',
    });
    const rota = await app.inject('/nada');
    expect(rota.json()).toMatchObject({ status: 404, detail: 'GET /nada não existe.' });
  });

  it('CORS libera qualquer origem', async () => {
    const res = await app.inject({ url: '/teams', headers: { origin: 'http://exemplo.test' } });
    expect(res.headers['access-control-allow-origin']).toBe('*');
  });

  it('expõe o documento OpenAPI', async () => {
    const doc = (await app.inject('/openapi.json')).json<{ openapi: string; paths: object }>();
    expect(doc.openapi).toMatch(/^3\./);
    expect(Object.keys(doc.paths)).toEqual(
      expect.arrayContaining(['/teams', '/teams/{id}', '/drivers', '/drivers/{id}']),
    );
  });
});

describe('validação', () => {
  it('400 com erros por campo', async () => {
    const res = await app.inject({ method: 'POST', url: '/drivers', payload: { name: 'X' } });
    expect(res.statusCode).toBe(400);
    const body = res.json<{ title: string; errors: { field: string }[] }>();
    expect(body.title).toBe('Dados inválidos');
    expect(body.errors[0]!.field).toMatch(/^body/);
  });

  it('400 para id e query inválidos', async () => {
    expect((await app.inject('/teams/abc')).statusCode).toBe(400);
    const res = await app.inject('/drivers?limit=500');
    expect(res.json<{ errors: { field: string }[] }>().errors[0]!.field).toBe('querystring.limit');
  });

  it('400 para JSON malformado e 413 para corpo grande', async () => {
    const malformado = await app.inject({
      method: 'POST',
      url: '/teams',
      headers: { 'content-type': 'application/json' },
      payload: '{',
    });
    expect(malformado.statusCode).toBe(400);
    expect(malformado.json()).toMatchObject({ title: 'Requisição inválida' });
    const grande = await app.inject({
      method: 'POST',
      url: '/teams',
      payload: { name: 'x'.repeat(20_000), base: 'y' },
    });
    expect(grande.statusCode).toBe(413);
  });
});

describe('escrita e integridade', () => {
  it('CRUD de equipe', async () => {
    const criada = await app.inject({
      method: 'POST',
      url: '/teams',
      payload: { name: 'Cometa Verde', base: 'Natal, Brasil' },
    });
    expect(criada.statusCode).toBe(201);
    expect(criada.headers.location).toBe('/teams/7');
    const editada = await app.inject({
      method: 'PUT',
      url: '/teams/7',
      payload: { name: 'Cometa Verde', base: 'Maceió, Brasil' },
    });
    expect(editada.json()).toMatchObject({ base: 'Maceió, Brasil' });
    const removida = await app.inject({ method: 'DELETE', url: '/teams/7' });
    expect(removida.statusCode).toBe(204);
    expect(removida.body).toBe('');
  });

  it('409 ao remover equipe com pilotos', async () => {
    const res = await app.inject({ method: 'DELETE', url: '/teams/1' });
    expect(res.statusCode).toBe(409);
  });

  it('CRUD de piloto com equipe existente e número único', async () => {
    const semEquipe = await app.inject({
      method: 'POST',
      url: '/drivers',
      payload: { name: 'Teo Ramos', teamId: 42, carNumber: 50 },
    });
    expect(semEquipe.statusCode).toBe(422);
    const repetido = await app.inject({
      method: 'POST',
      url: '/drivers',
      payload: { name: 'Teo Ramos', teamId: 4, carNumber: 7 },
    });
    expect(repetido.statusCode).toBe(409);
    const criado = await app.inject({
      method: 'POST',
      url: '/drivers',
      payload: { name: 'Teo Ramos', teamId: 4, carNumber: 50 },
    });
    expect(criado.statusCode).toBe(201);
    expect(criado.headers.location).toBe('/drivers/5');
    const editado = await app.inject({
      method: 'PUT',
      url: '/drivers/5',
      payload: { name: 'Teo Ramos', teamId: 5, carNumber: 51 },
    });
    expect(editado.json()).toMatchObject({ teamId: 5, carNumber: 51 });
    expect((await app.inject({ method: 'DELETE', url: '/drivers/5' })).statusCode).toBe(204);
  });
});

describe('injeção e falhas', () => {
  it('usa o repositório injetado', async () => {
    const seed = seedRepositories();
    const proprio = await buildApp({
      repositories: { teams: new InMemoryRepository<Team>(), drivers: seed.drivers },
    });
    expect((await proprio.inject('/teams')).json()).toMatchObject({ total: 0 });
    await proprio.close();
  });

  it('500 sem vazar a mensagem interna', async () => {
    const quebrado: Repository<Team> = {
      all: () => {
        throw new Error('segredo');
      },
      findById: vi.fn(),
      insert: vi.fn(),
      replace: vi.fn(),
      remove: vi.fn(),
    };
    const falho = await buildApp({
      repositories: { teams: quebrado, drivers: seedRepositories().drivers },
      logger: { level: 'silent' },
    });
    const res = await falho.inject('/teams');
    expect(res.statusCode).toBe(500);
    expect(res.json()).toEqual({ type: 'about:blank', title: 'Erro interno', status: 500 });
    await falho.close();
  });
});
