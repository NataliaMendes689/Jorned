import request from 'supertest';
import { describe, expect, it } from 'vitest';
import type { UserService } from '../src/application/user-service.js';
import { createApp } from '../src/http/app.js';
import { FIXED_NOW, idOf, makeService } from './fixtures.js';

function makeApp() {
  return createApp({ userService: makeService().service });
}

const PROBLEM = /application\/problem\+json/;

interface ProblemBody {
  title: string;
  status: number;
  errors: { field: string; message: string }[];
}

const problemOf = (response: request.Response) => response.body as ProblemBody;

describe('API HTTP (integração com supertest)', () => {
  it('ciclo completo: cria, lista, busca, deleta e confirma 404', async () => {
    const app = makeApp();

    const created = await request(app)
      .post('/users')
      .send({ name: 'Nath', email: 'Nath@Test.com' })
      .expect(201);
    expect(created.headers.location).toBe(`/users/${idOf(1)}`);
    expect(created.body).toEqual({
      id: idOf(1),
      name: 'Nath',
      email: 'nath@test.com',
      createdAt: FIXED_NOW.toISOString(),
    });

    await request(app).get('/users').expect(200, [created.body]);
    await request(app)
      .get(`/users/${idOf(1)}`)
      .expect(200, created.body);
    await request(app)
      .delete(`/users/${idOf(1)}`)
      .expect(204, '');
    const gone = await request(app)
      .delete(`/users/${idOf(1)}`)
      .expect(404);
    expect(gone.headers['content-type']).toMatch(PROBLEM);
    expect(gone.body).toMatchObject({ title: 'Usuário não encontrado', status: 404 });
    await request(app)
      .get(`/users/${idOf(1)}`)
      .expect(404);
  });

  it.each([
    [{ email: 'nath@test.com' }, 'name', 'name é obrigatório'],
    [{ name: 'Nath' }, 'email', 'email é obrigatório'],
    [{ name: 'Nath', email: '   ' }, 'email', 'email é obrigatório'],
    [{ name: 'Nath', email: 'nath@' }, 'email', 'email inválido'],
    [{ name: 'N', email: 'nath@test.com' }, 'name', 'name precisa de pelo menos 2 caracteres'],
    [
      { name: 'Nath', email: 'nath@test.com', admin: true },
      '(corpo)',
      'campos não permitidos: admin',
    ],
    [[{ name: 'Nath', email: 'nath@test.com' }], '(corpo)', 'o corpo precisa ser um objeto JSON'],
  ])('POST %j responde 400 apontando o campo', async (body, field, message) => {
    const response = await request(makeApp()).post('/users').send(body).expect(400);
    expect(response.headers['content-type']).toMatch(PROBLEM);
    expect(response.body).toMatchObject({ title: 'Dados inválidos', status: 400 });
    expect(problemOf(response).errors).toContainEqual({ field, message });
  });

  it('POST sem corpo responde 400 com os dois campos', async () => {
    const response = await request(makeApp()).post('/users').expect(400);
    expect(problemOf(response).errors.map((e) => e.field)).toEqual(['name', 'email']);
  });

  it('e-mail duplicado responde 409', async () => {
    const app = makeApp();
    await request(app).post('/users').send({ name: 'Nath', email: 'nath@test.com' }).expect(201);
    const response = await request(app)
      .post('/users')
      .send({ name: 'Outra', email: 'NATH@test.com' })
      .expect(409);
    expect(response.body).toMatchObject({ title: 'E-mail já cadastrado', status: 409 });
  });

  it('DELETE com id que não é UUID responde 400 sem tocar no service', async () => {
    const response = await request(makeApp()).delete('/users/abc').expect(400);
    expect(problemOf(response).errors).toEqual([
      { field: 'id', message: 'id precisa ser um UUID' },
    ]);
  });

  it('JSON malformado e corpo grande demais viram Problem Details', async () => {
    const app = makeApp();
    const malformed = await request(app)
      .post('/users')
      .set('content-type', 'application/json')
      .send('{"name":')
      .expect(400);
    expect(malformed.body).toMatchObject({ title: 'JSON malformado', status: 400 });

    const huge = await request(app)
      .post('/users')
      .send({ name: 'x'.repeat(11_000), email: 'a@b.co' })
      .expect(413);
    expect(huge.body).toMatchObject({ title: 'Corpo grande demais', status: 413 });
  });

  it('rota inexistente responde 404 em Problem Details', async () => {
    const response = await request(makeApp()).delete('/user').expect(404);
    expect(response.body).toMatchObject({
      title: 'Rota não encontrada',
      detail: 'DELETE /user não existe.',
    });
  });

  it('erro inesperado vira 500 sem vazar detalhes internos', async () => {
    const failing = {
      getAllUsers: () => {
        throw new Error('conexão com o banco caiu: senha=123');
      },
    } as unknown as UserService;
    const response = await request(createApp({ userService: failing }))
      .get('/users')
      .expect(500);
    expect(response.body).toEqual({ type: 'about:blank', title: 'Erro interno', status: 500 });
  });

  it('raiz e health respondem e o cabeçalho x-powered-by some', async () => {
    const app = makeApp();
    const root = await request(app).get('/').expect(200);
    expect(root.body).toEqual({ message: 'DioBank API', users: '/users' });
    expect(root.headers['x-powered-by']).toBeUndefined();
    await request(app).get('/health').expect(200, { status: 'ok' });
  });
});
