import request from 'supertest';
import { describe, expect, it } from 'vitest';
import { createApp } from '../src/app.js';
import type { LeagueService } from '../src/services/league-service.js';
import { makeService, NEW_PLAYER, STATS } from './fixtures.js';

const makeApp = () => createApp(makeService().service);
const PROBLEM = /application\/problem\+json/;

interface ProblemBody {
  title: string;
  status: number;
  detail?: string;
  errors: { field: string; message: string }[];
}
const problemOf = (response: request.Response) => response.body as ProblemBody;

describe('API de jogadores', () => {
  it('GET /api/players lista paginado e filtra', async () => {
    const app = makeApp();
    const all = await request(app).get('/api/players').expect(200);
    expect(all.body).toMatchObject({ page: 1, limit: 20, total: 5 });

    const filtered = await request(app)
      .get('/api/players?club=1&position=Lateral&nationality=brasil&limit=1')
      .expect(200);
    expect(filtered.body).toMatchObject({
      total: 1,
      limit: 1,
      data: [{ name: 'Rafael Quaresmo' }],
    });
  });

  it.each([
    ['page=0', 'page', 'page começa em 1'],
    ['limit=500', 'limit', 'limit vai de 1 a 100'],
    ['club=abc', 'club', 'club precisa ser o id do clube'],
    [
      'position=Ponta',
      'position',
      'position deve ser um de: Goleiro, Zagueiro, Lateral, Meio-campista, Atacante',
    ],
    ['nationality=', 'nationality', 'nationality não pode ser vazio'],
  ])('GET /api/players?%s responde 400', async (query, field, message) => {
    const response = await request(makeApp()).get(`/api/players?${query}`).expect(400);
    expect(problemOf(response).errors).toContainEqual({ field, message });
  });

  it('ciclo completo: cria, busca, atualiza estatísticas, remove', async () => {
    const app = makeApp();
    const created = await request(app).post('/api/players').send(NEW_PLAYER).expect(201);
    expect(created.headers.location).toBe('/api/players/6');
    expect(created.body).toEqual({ id: 6, ...NEW_PLAYER });

    await request(app).get('/api/players/6').expect(200, created.body);
    const patched = await request(app).patch('/api/players/6').send({ overall: 85 }).expect(200);
    expect(patched.body).toMatchObject({ statistics: { ...STATS, overall: 85 } });

    await request(app).delete('/api/players/6').expect(204, '');
    const gone = await request(app).get('/api/players/6').expect(404);
    expect(gone.headers['content-type']).toMatch(PROBLEM);
    expect(gone.body).toMatchObject({
      title: 'Recurso não encontrado',
      detail: 'Não existe jogador com id 6.',
    });
  });

  it.each([
    [{ ...NEW_PLAYER, name: undefined }, 'name', 'name é obrigatório'],
    [{ ...NEW_PLAYER, name: 'R' }, 'name', 'name precisa de pelo menos 2 caracteres'],
    [{ ...NEW_PLAYER, clubId: '6' }, 'clubId', 'clubId é obrigatório e numérico'],
    [
      { ...NEW_PLAYER, position: 'Ponta' },
      'position',
      'position deve ser um de: Goleiro, Zagueiro, Lateral, Meio-campista, Atacante',
    ],
    [
      { ...NEW_PLAYER, statistics: undefined },
      'statistics',
      'statistics é obrigatório, com overall, pace, shooting, passing, dribbling, defending, physical',
    ],
    [
      { ...NEW_PLAYER, statistics: { ...STATS, speed: 1 } },
      'statistics',
      'statistics não aceita: speed',
    ],
    [
      { ...NEW_PLAYER, statistics: { ...STATS, pace: 120 } },
      'statistics.pace',
      'pace vai de 0 a 99',
    ],
    [
      { ...NEW_PLAYER, statistics: { ...STATS, pace: 1.5 } },
      'statistics.pace',
      'pace precisa ser inteiro',
    ],
    [{ ...NEW_PLAYER, admin: true }, '(corpo)', 'campos não permitidos: admin'],
    [[NEW_PLAYER], '(corpo)', 'o corpo precisa ser um objeto JSON'],
  ])('POST /api/players %j responde 400 apontando o campo', async (body, field, message) => {
    const response = await request(makeApp()).post('/api/players').send(body).expect(400);
    expect(response.headers['content-type']).toMatch(PROBLEM);
    expect(response.body).toMatchObject({ title: 'Dados inválidos', status: 400 });
    expect(problemOf(response).errors).toContainEqual({ field, message });
  });

  it('POST com clube inexistente responde 422', async () => {
    const response = await request(makeApp())
      .post('/api/players')
      .send({ ...NEW_PLAYER, clubId: 42 })
      .expect(422);
    expect(response.body).toMatchObject({ title: 'Regra de negócio violada', status: 422 });
  });

  it.each([
    [
      {},
      '(corpo)',
      'informe ao menos um atributo: overall, pace, shooting, passing, dribbling, defending, physical',
    ],
    [{ pace: 'rápido' }, 'pace', 'pace precisa ser um número'],
    [{ pace: -1 }, 'pace', 'pace vai de 0 a 99'],
  ])('PATCH %j responde 400', async (body, field, message) => {
    const response = await request(makeApp()).patch('/api/players/1').send(body).expect(400);
    expect(problemOf(response).errors).toContainEqual({ field, message });
  });

  it('PATCH e DELETE de jogador inexistente respondem 404; id inválido responde 400', async () => {
    const app = makeApp();
    await request(app).patch('/api/players/99').send({ pace: 1 }).expect(404);
    await request(app).delete('/api/players/99').expect(404);
    const invalid = await request(app).get('/api/players/abc').expect(400);
    expect(problemOf(invalid).errors).toEqual([
      { field: 'id', message: 'id precisa ser um número' },
    ]);
    const negative = await request(app).delete('/api/players/-3').expect(400);
    expect(problemOf(negative).errors[0]?.message).toBe('id precisa ser um inteiro positivo');
  });
});

describe('API de clubes', () => {
  it('lista, cria, impede remover clube com elenco e remove clube vazio', async () => {
    const app = makeApp();
    const list = await request(app).get('/api/clubs?limit=2').expect(200);
    expect(list.body).toMatchObject({ total: 6, limit: 2 });

    const created = await request(app)
      .post('/api/clubs')
      .send({ name: 'Estrela do Cais', city: 'Cais', country: 'Itália' })
      .expect(201);
    expect(created.headers.location).toBe('/api/clubs/7');

    await request(app)
      .post('/api/clubs')
      .send({ name: 'Estrela do Cais', city: 'Outra', country: 'Itália' })
      .expect(409);
    const busy = await request(app).delete('/api/clubs/1').expect(409);
    expect(busy.body).toMatchObject({ title: 'Conflito' });
    await request(app).delete('/api/clubs/7').expect(204, '');
    await request(app).delete('/api/clubs/7').expect(404);
  });

  it('POST /api/clubs sem campos responde 400 com os três', async () => {
    const response = await request(makeApp()).post('/api/clubs').send({}).expect(400);
    expect(problemOf(response).errors.map((e) => e.field)).toEqual(['name', 'city', 'country']);
  });
});

describe('infraestrutura HTTP', () => {
  it('CORS, health e sem x-powered-by', async () => {
    const response = await request(makeApp())
      .get('/health')
      .set('Origin', 'http://exemplo.test')
      .expect(200, { status: 'ok' });
    expect(response.headers['access-control-allow-origin']).toBe('*');
    expect(response.headers['x-powered-by']).toBeUndefined();
  });

  it('JSON malformado vira 400 e corpo grande vira 413', async () => {
    const app = makeApp();
    const malformed = await request(app)
      .post('/api/clubs')
      .set('content-type', 'application/json')
      .send('{"name":')
      .expect(400);
    expect(malformed.body).toMatchObject({ title: 'JSON malformado' });
    const huge = await request(app)
      .post('/api/clubs')
      .send({ name: 'x'.repeat(11_000) })
      .expect(413);
    expect(huge.body).toMatchObject({ title: 'Corpo grande demais' });
  });

  it('rota inexistente responde 404 em Problem Details', async () => {
    const response = await request(makeApp()).get('/api/estadios').expect(404);
    expect(response.body).toMatchObject({
      title: 'Rota não encontrada',
      detail: 'GET /api/estadios não existe.',
    });
  });

  it('erro inesperado vira 500 sem vazar detalhes', async () => {
    const failing = {
      listClubs: () => Promise.reject(new Error('disco cheio em /segredo')),
    } as unknown as LeagueService;
    const response = await request(createApp(failing)).get('/api/clubs').expect(500);
    expect(response.body).toEqual({ type: 'about:blank', title: 'Erro interno', status: 500 });
  });
});
