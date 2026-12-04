import { describe, expect, it } from 'vitest';
import {
  ChampionshipService,
  normalize,
  paginate,
} from '../src/application/championship-service.js';
import { DomainError } from '../src/domain/errors.js';
import type { Driver, Team } from '../src/domain/model.js';
import {
  InMemoryRepository,
  seedRepositories,
} from '../src/infrastructure/in-memory-repository.js';

const page = { page: 1, limit: 50 };

function makeService() {
  const teams = new InMemoryRepository<Team>([
    { name: 'Equipe Ágil', base: 'Base A' },
    { name: 'Equipe Beta', base: 'Base B' },
  ]);
  const drivers = new InMemoryRepository<Driver>([
    { name: 'Piloto Um', teamId: 1, carNumber: 10 },
    { name: 'Piloto Dois', teamId: 2, carNumber: 20 },
  ]);
  return new ChampionshipService(teams, drivers);
}

function expectDomain(fn: () => unknown, status: number) {
  try {
    fn();
    expect.unreachable();
  } catch (error) {
    expect(error).toBeInstanceOf(DomainError);
    expect((error as DomainError).status).toBe(status);
  }
}

describe('helpers', () => {
  it('normaliza acentos, caixa e espaços', () => {
    expect(normalize('  Falcão AZUL ')).toBe('falcao azul');
  });

  it('pagina fatiando a lista e mantendo o total', () => {
    expect(paginate([1, 2, 3, 4, 5], { page: 2, limit: 2 })).toEqual({
      data: [3, 4],
      page: 2,
      limit: 2,
      total: 5,
    });
  });
});

describe('InMemoryRepository', () => {
  it('gera ids sequenciais e devolve cópias', () => {
    const repo = new InMemoryRepository<Team>();
    const created = repo.insert({ name: 'X', base: 'Y' });
    created.name = 'alterado';
    expect(repo.findById(1)?.name).toBe('X');
    expect(repo.findById(2)).toBeUndefined();
    expect(repo.remove(1)).toBe(true);
    expect(repo.remove(1)).toBe(false);
  });

  it('semeia seis equipes e quatro pilotos fictícios', () => {
    const { teams, drivers } = seedRepositories();
    expect(teams.all()).toHaveLength(6);
    expect(drivers.all()).toHaveLength(4);
  });
});

describe('ChampionshipService: equipes', () => {
  it('lista com busca sem acento', () => {
    const service = makeService();
    expect(service.listTeams({ ...page, search: 'agil' }).data.map((t) => t.id)).toEqual([1]);
    expect(service.listTeams(page).total).toBe(2);
  });

  it('cria, atualiza e recusa nome repetido', () => {
    const service = makeService();
    const team = service.createTeam({ name: 'Nova', base: 'Base C' });
    expect(team.id).toBe(3);
    expectDomain(() => service.createTeam({ name: 'equipe agil', base: 'Z' }), 409);
    expect(service.updateTeam(1, { name: 'Equipe Ágil', base: 'Outra' }).base).toBe('Outra');
    expectDomain(() => service.updateTeam(1, { name: 'Equipe Beta', base: 'Z' }), 409);
    expectDomain(() => service.updateTeam(99, { name: 'Qualquer', base: 'Z' }), 404);
  });

  it('não remove equipe com pilotos, mas remove equipe vazia', () => {
    const service = makeService();
    expectDomain(() => {
      service.deleteTeam(1);
    }, 409);
    service.deleteDriver(1);
    service.deleteTeam(1);
    expectDomain(() => service.getTeam(1), 404);
  });
});

describe('ChampionshipService: pilotos', () => {
  it('filtra por equipe e por nome', () => {
    const service = makeService();
    expect(service.listDrivers({ ...page, teamId: 2 }).data.map((d) => d.id)).toEqual([2]);
    expect(service.listDrivers({ ...page, search: 'UM' }).data.map((d) => d.id)).toEqual([1]);
    expect(service.listDrivers(page).total).toBe(2);
  });

  it('exige equipe existente e número de carro único', () => {
    const service = makeService();
    expectDomain(() => service.createDriver({ name: 'Novo', teamId: 9, carNumber: 5 }), 422);
    expectDomain(() => service.createDriver({ name: 'Novo', teamId: 1, carNumber: 20 }), 409);
    expect(service.createDriver({ name: 'Novo', teamId: 1, carNumber: 5 }).id).toBe(3);
  });

  it('atualiza mantendo o próprio número e recusa o de outro', () => {
    const service = makeService();
    expect(service.updateDriver(1, { name: 'Renomeado', teamId: 2, carNumber: 10 }).name).toBe(
      'Renomeado',
    );
    expectDomain(() => service.updateDriver(1, { name: 'X1', teamId: 1, carNumber: 20 }), 409);
    expectDomain(() => service.updateDriver(9, { name: 'X1', teamId: 1, carNumber: 30 }), 404);
    expectDomain(() => {
      service.deleteDriver(9);
    }, 404);
  });
});
