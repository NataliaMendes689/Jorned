import type { RequestHandler } from 'express';
import { createClubSchema, idParamsSchema, paginationSchema } from '../http/schemas.js';
import type { LeagueService } from '../services/league-service.js';

export class ClubsController {
  constructor(private readonly service: LeagueService) {}

  list: RequestHandler = async (request, response) => {
    response.json(await this.service.listClubs(paginationSchema.parse(request.query)));
  };

  create: RequestHandler = async (request, response) => {
    const club = await this.service.createClub(createClubSchema.parse(request.body));
    response
      .status(201)
      .location(`/api/clubs/${String(club.id)}`)
      .json(club);
  };

  remove: RequestHandler = async (request, response) => {
    const { id } = idParamsSchema.parse(request.params);
    await this.service.deleteClub(id);
    response.status(204).end();
  };
}
