import cors from 'cors';
import express, { type Express } from 'express';
import { errorHandler, notFoundHandler } from './http/problem.js';
import { createRouter } from './routes.js';
import type { LeagueService } from './services/league-service.js';

/** Monta a aplicação sem abrir porta: os testes usam supertest direto nela. */
export function createApp(service: LeagueService): Express {
  const app = express();
  app.disable('x-powered-by');
  app.use(cors());
  app.use(express.json({ limit: '10kb' }));

  app.get('/health', (_request, response) => {
    response.json({ status: 'ok' });
  });
  app.use('/api', createRouter(service));
  app.use(notFoundHandler);
  app.use(errorHandler);
  return app;
}
