import { Router } from 'express';
import { ClubsController } from './controllers/clubs-controller.js';
import { PlayersController } from './controllers/players-controller.js';
import type { LeagueService } from './services/league-service.js';

/** Todas as rotas da API, montadas sob o prefixo /api pelo app. */
export function createRouter(service: LeagueService): Router {
  const players = new PlayersController(service);
  const clubs = new ClubsController(service);
  const router = Router();

  router.get('/players', players.list);
  router.get('/players/:id', players.get);
  router.post('/players', players.create);
  router.patch('/players/:id', players.updateStatistics);
  router.delete('/players/:id', players.remove);

  router.get('/clubs', clubs.list);
  router.post('/clubs', clubs.create);
  router.delete('/clubs/:id', clubs.remove);

  return router;
}
