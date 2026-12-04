import type { RequestHandler } from 'express';
import {
  createPlayerSchema,
  idParamsSchema,
  playerQuerySchema,
  statisticsPatchSchema,
} from '../http/schemas.js';
import type { LeagueService } from '../services/league-service.js';

/** Traduz HTTP em chamadas ao service; a validação lança ZodError, tratado pelo errorHandler. */
export class PlayersController {
  constructor(private readonly service: LeagueService) {}

  list: RequestHandler = async (request, response) => {
    const { club, ...rest } = playerQuerySchema.parse(request.query);
    response.json(await this.service.listPlayers({ ...rest, clubId: club }));
  };

  get: RequestHandler = async (request, response) => {
    const { id } = idParamsSchema.parse(request.params);
    response.json(await this.service.getPlayer(id));
  };

  create: RequestHandler = async (request, response) => {
    const body = createPlayerSchema.parse(request.body);
    const player = await this.service.createPlayer(body);
    response
      .status(201)
      .location(`/api/players/${String(player.id)}`)
      .json(player);
  };

  updateStatistics: RequestHandler = async (request, response) => {
    const { id } = idParamsSchema.parse(request.params);
    const statistics = statisticsPatchSchema.parse(request.body);
    response.json(await this.service.updateStatistics(id, statistics));
  };

  remove: RequestHandler = async (request, response) => {
    const { id } = idParamsSchema.parse(request.params);
    await this.service.deletePlayer(id);
    response.status(204).end();
  };
}
