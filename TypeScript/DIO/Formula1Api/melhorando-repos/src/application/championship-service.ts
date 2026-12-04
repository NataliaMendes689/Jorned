import { conflict, notFound, unprocessable } from '../domain/errors.js';
import type {
  Driver,
  DriverInput,
  DriverQuery,
  Page,
  PageQuery,
  Team,
  TeamInput,
} from '../domain/model.js';
import type { Repository } from './ports.js';

/** Minúsculas e sem acentos, para busca tolerante. */
export function normalize(text: string): string {
  return text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim();
}

export function paginate<T>(items: T[], { page, limit }: PageQuery): Page<T> {
  const start = (page - 1) * limit;
  return { data: items.slice(start, start + limit), page, limit, total: items.length };
}

/**
 * Regras do campeonato. Invariantes:
 * - nome de equipe é único (sem diferenciar maiúsculas e acentos);
 * - todo piloto aponta para uma equipe existente;
 * - número de carro é único entre os pilotos;
 * - equipe com pilotos não pode ser removida.
 */
export class ChampionshipService {
  constructor(
    private readonly teams: Repository<Team>,
    private readonly drivers: Repository<Driver>,
  ) {}

  listTeams(query: PageQuery): Page<Team> {
    const term = query.search && normalize(query.search);
    const items = this.teams.all().filter((t) => !term || normalize(t.name).includes(term));
    return paginate(items, query);
  }

  getTeam(id: number): Team {
    const team = this.teams.findById(id);
    if (!team) throw notFound('Equipe', id);
    return team;
  }

  createTeam(input: TeamInput): Team {
    this.assertUniqueTeamName(input.name);
    return this.teams.insert(input);
  }

  updateTeam(id: number, input: TeamInput): Team {
    this.getTeam(id);
    this.assertUniqueTeamName(input.name, id);
    const team = { ...input, id };
    this.teams.replace(team);
    return team;
  }

  deleteTeam(id: number): void {
    this.getTeam(id);
    const count = this.drivers.all().filter((d) => d.teamId === id).length;
    if (count > 0) throw conflict(`Equipe ${id} tem ${count} piloto(s) e não pode ser removida.`);
    this.teams.remove(id);
  }

  listDrivers(query: DriverQuery): Page<Driver> {
    const term = query.search && normalize(query.search);
    const items = this.drivers
      .all()
      .filter((d) => query.teamId === undefined || d.teamId === query.teamId)
      .filter((d) => !term || normalize(d.name).includes(term));
    return paginate(items, query);
  }

  getDriver(id: number): Driver {
    const driver = this.drivers.findById(id);
    if (!driver) throw notFound('Piloto', id);
    return driver;
  }

  createDriver(input: DriverInput): Driver {
    this.assertDriverRules(input);
    return this.drivers.insert(input);
  }

  updateDriver(id: number, input: DriverInput): Driver {
    this.getDriver(id);
    this.assertDriverRules(input, id);
    const driver = { ...input, id };
    this.drivers.replace(driver);
    return driver;
  }

  deleteDriver(id: number): void {
    this.getDriver(id);
    this.drivers.remove(id);
  }

  private assertUniqueTeamName(name: string, ignoreId?: number): void {
    const key = normalize(name);
    if (this.teams.all().some((t) => t.id !== ignoreId && normalize(t.name) === key)) {
      throw conflict(`Já existe uma equipe chamada "${name}".`);
    }
  }

  private assertDriverRules(input: DriverInput, ignoreId?: number): void {
    if (!this.teams.findById(input.teamId)) {
      throw unprocessable(`Equipe ${input.teamId} não existe.`);
    }
    if (this.drivers.all().some((d) => d.id !== ignoreId && d.carNumber === input.carNumber)) {
      throw conflict(`O carro número ${input.carNumber} já pertence a outro piloto.`);
    }
  }
}
