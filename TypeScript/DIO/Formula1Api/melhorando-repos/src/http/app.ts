import cors from '@fastify/cors';
import swagger from '@fastify/swagger';
import type { TypeBoxTypeProvider } from '@fastify/type-provider-typebox';
import fastify, { type FastifyInstance, type FastifyServerOptions } from 'fastify';
import type { Repository } from '../application/ports.js';
import { ChampionshipService } from '../application/championship-service.js';
import type { Driver as DriverEntity, Team as TeamEntity } from '../domain/model.js';
import { seedRepositories } from '../infrastructure/in-memory-repository.js';
import { errorHandler, notFoundHandler } from './problem.js';
import {
  Driver,
  DriverBody,
  DriverPage,
  DriverQuery,
  IdParams,
  Problem,
  Removed,
  Team,
  TeamBody,
  TeamPage,
  TeamQuery,
} from './schemas.js';

export interface AppOptions {
  repositories?: { teams: Repository<TeamEntity>; drivers: Repository<DriverEntity> };
  logger?: FastifyServerOptions['logger'];
}

const problems = (...codes: number[]) =>
  Object.fromEntries(codes.map((code) => [code, Problem])) as Record<number, typeof Problem>;

/** Monta a aplicação sem abrir porta; os testes usam `app.inject`. */
export async function buildApp(options: AppOptions = {}): Promise<FastifyInstance> {
  const { teams, drivers } = options.repositories ?? seedRepositories();
  const service = new ChampionshipService(teams, drivers);

  const app = fastify({
    logger: options.logger ?? false,
    bodyLimit: 10 * 1024,
    ajv: { customOptions: { removeAdditional: false, coerceTypes: true } },
  }).withTypeProvider<TypeBoxTypeProvider>();

  app.setErrorHandler(errorHandler);
  app.setNotFoundHandler(notFoundHandler);
  await app.register(cors, { origin: '*', methods: ['GET', 'POST', 'PUT', 'DELETE'] });
  await app.register(swagger, {
    openapi: {
      info: { title: 'Fórmula 1 fictícia', version: '2.0.0' },
      tags: [{ name: 'teams' }, { name: 'drivers' }],
    },
  });

  app.get('/health', { schema: { hide: true } }, () => ({ status: 'ok' }));
  app.get('/openapi.json', { schema: { hide: true } }, () => app.swagger());

  app.get(
    '/teams',
    { schema: { tags: ['teams'], querystring: TeamQuery, response: { 200: TeamPage } } },
    (request) => service.listTeams(request.query),
  );
  app.get(
    '/teams/:id',
    {
      schema: {
        tags: ['teams'],
        params: IdParams,
        response: { 200: Team, ...problems(400, 404) },
      },
    },
    (request) => service.getTeam(request.params.id),
  );
  app.post(
    '/teams',
    {
      schema: { tags: ['teams'], body: TeamBody, response: { 201: Team, ...problems(400, 409) } },
    },
    (request, reply) => {
      const team = service.createTeam(request.body);
      void reply.code(201).header('location', `/teams/${team.id}`);
      return team;
    },
  );
  app.put(
    '/teams/:id',
    {
      schema: {
        tags: ['teams'],
        params: IdParams,
        body: TeamBody,
        response: { 200: Team, ...problems(400, 404, 409) },
      },
    },
    (request) => service.updateTeam(request.params.id, request.body),
  );
  app.delete(
    '/teams/:id',
    {
      schema: {
        tags: ['teams'],
        params: IdParams,
        response: { 204: Removed, ...problems(400, 404, 409) },
      },
    },
    (request, reply) => {
      service.deleteTeam(request.params.id);
      void reply.code(204).send(null);
    },
  );

  app.get(
    '/drivers',
    { schema: { tags: ['drivers'], querystring: DriverQuery, response: { 200: DriverPage } } },
    (request) => service.listDrivers(request.query),
  );
  app.get(
    '/drivers/:id',
    {
      schema: {
        tags: ['drivers'],
        params: IdParams,
        response: { 200: Driver, ...problems(400, 404) },
      },
    },
    (request) => service.getDriver(request.params.id),
  );
  app.post(
    '/drivers',
    {
      schema: {
        tags: ['drivers'],
        body: DriverBody,
        response: { 201: Driver, ...problems(400, 409, 422) },
      },
    },
    (request, reply) => {
      const driver = service.createDriver(request.body);
      void reply.code(201).header('location', `/drivers/${driver.id}`);
      return driver;
    },
  );
  app.put(
    '/drivers/:id',
    {
      schema: {
        tags: ['drivers'],
        params: IdParams,
        body: DriverBody,
        response: { 200: Driver, ...problems(400, 404, 409, 422) },
      },
    },
    (request) => service.updateDriver(request.params.id, request.body),
  );
  app.delete(
    '/drivers/:id',
    {
      schema: {
        tags: ['drivers'],
        params: IdParams,
        response: { 204: Removed, ...problems(400, 404) },
      },
    },
    (request, reply) => {
      service.deleteDriver(request.params.id);
      void reply.code(204).send(null);
    },
  );

  await app.ready();
  return app;
}
