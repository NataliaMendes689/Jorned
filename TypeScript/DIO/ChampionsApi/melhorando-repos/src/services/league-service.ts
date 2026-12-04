import type { Club } from '../models/club.js';
import { ConflictError, NotFoundError, UnprocessableError } from '../models/errors.js';
import type { LeagueData, Page } from '../models/league.js';
import type { Player, Position } from '../models/player.js';
import type { Statistics } from '../models/statistics.js';
import type { LeagueRepository } from '../repositories/league-repository.js';

export interface Pagination {
  page: number;
  limit: number;
}

export interface PlayerFilters extends Pagination {
  clubId?: number | undefined;
  position?: Position | undefined;
  nationality?: string | undefined;
}

export type NewPlayer = Omit<Player, 'id'>;
export type StatisticsPatch = { [K in keyof Statistics]?: number | undefined };
export type NewClub = Omit<Club, 'id'>;

/** Compara textos sem diferenciar maiúsculas nem acentos. */
const normalize = (text: string) =>
  text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim();

const nextId = (items: { id: number }[]) => items.reduce((max, { id }) => Math.max(max, id), 0) + 1;

function paginate<T>(items: T[], { page, limit }: Pagination): Page<T> {
  const start = (page - 1) * limit;
  return { data: items.slice(start, start + limit), page, limit, total: items.length };
}

/**
 * Regras da liga. Toda escrita passa por uma fila, então duas requisições
 * simultâneas nunca leem o mesmo estado e perdem uma alteração.
 */
export class LeagueService {
  private queue: Promise<unknown> = Promise.resolve();

  constructor(private readonly repository: LeagueRepository) {}

  async listPlayers(filters: PlayerFilters): Promise<Page<Player>> {
    const { players } = await this.repository.load();
    const nationality =
      filters.nationality === undefined ? undefined : normalize(filters.nationality);
    const matches = players.filter(
      (player) =>
        (filters.clubId === undefined || player.clubId === filters.clubId) &&
        (filters.position === undefined || player.position === filters.position) &&
        (nationality === undefined || normalize(player.nationality) === nationality),
    );
    return paginate(matches, filters);
  }

  async getPlayer(id: number): Promise<Player> {
    const { players } = await this.repository.load();
    return findPlayer(players, id);
  }

  createPlayer(input: NewPlayer): Promise<Player> {
    return this.write((data) => {
      ensureClubExists(data.clubs, input.clubId);
      const player: Player = { id: nextId(data.players), ...input };
      data.players.push(player);
      return player;
    });
  }

  updateStatistics(id: number, statistics: StatisticsPatch): Promise<Player> {
    return this.write((data) => {
      const player = findPlayer(data.players, id);
      for (const [key, value] of Object.entries(statistics) as [keyof Statistics, number][]) {
        player.statistics[key] = value;
      }
      return player;
    });
  }

  deletePlayer(id: number): Promise<void> {
    return this.write((data) => {
      findPlayer(data.players, id);
      data.players = data.players.filter((player) => player.id !== id);
    });
  }

  async listClubs(pagination: Pagination): Promise<Page<Club>> {
    const { clubs } = await this.repository.load();
    return paginate(clubs, pagination);
  }

  createClub(input: NewClub): Promise<Club> {
    return this.write((data) => {
      if (data.clubs.some((club) => normalize(club.name) === normalize(input.name))) {
        throw new ConflictError(`Já existe um clube chamado ${input.name}.`);
      }
      const club: Club = { id: nextId(data.clubs), ...input };
      data.clubs.push(club);
      return club;
    });
  }

  deleteClub(id: number): Promise<void> {
    return this.write((data) => {
      if (!data.clubs.some((club) => club.id === id)) {
        throw new NotFoundError(`Não existe clube com id ${id}.`);
      }
      const squad = data.players.filter((player) => player.clubId === id).length;
      if (squad > 0) {
        throw new ConflictError(`O clube ${id} ainda tem ${squad} jogador(es); remova-os antes.`);
      }
      data.clubs = data.clubs.filter((club) => club.id !== id);
    });
  }

  /** Carrega, aplica a mudança e salva, um de cada vez; se a mudança falhar, nada é gravado. */
  private write<T>(change: (data: LeagueData) => T): Promise<T> {
    const run = this.queue.then(async () => {
      const data = await this.repository.load();
      const result = change(data);
      await this.repository.save(data);
      return result;
    });
    this.queue = run.catch(() => undefined);
    return run;
  }
}

function findPlayer(players: Player[], id: number): Player {
  const player = players.find((current) => current.id === id);
  if (!player) throw new NotFoundError(`Não existe jogador com id ${id}.`);
  return player;
}

function ensureClubExists(clubs: Club[], clubId: number): void {
  if (!clubs.some((club) => club.id === clubId)) {
    throw new UnprocessableError(`O clube ${clubId} não existe; cadastre-o em POST /api/clubs.`);
  }
}
