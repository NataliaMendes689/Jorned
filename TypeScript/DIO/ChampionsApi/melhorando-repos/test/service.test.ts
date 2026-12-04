import { describe, expect, it } from 'vitest';
import { ConflictError, NotFoundError, UnprocessableError } from '../src/models/errors.js';
import { InMemoryLeagueRepository } from '../src/repositories/in-memory-league-repository.js';
import { LeagueService } from '../src/services/league-service.js';
import { makeService, NEW_PLAYER } from './fixtures.js';

const ALL = { page: 1, limit: 20 };

describe('LeagueService: jogadores', () => {
  it('lista todos com paginação', async () => {
    const { service } = makeService();
    const page = await service.listPlayers(ALL);
    expect(page.total).toBe(5);
    expect(page.data).toHaveLength(5);

    const second = await service.listPlayers({ page: 2, limit: 2 });
    expect(second).toMatchObject({ page: 2, limit: 2, total: 5 });
    expect(second.data.map((p) => p.id)).toEqual([3, 4]);
  });

  it('filtra por clube, posição e nacionalidade sem diferenciar acento ou caixa', async () => {
    const { service } = makeService();
    expect((await service.listPlayers({ ...ALL, clubId: 1 })).data.map((p) => p.id)).toEqual([
      1, 5,
    ]);
    expect((await service.listPlayers({ ...ALL, position: 'Goleiro' })).data[0]?.name).toBe(
      'Iker Belaunde',
    );
    expect((await service.listPlayers({ ...ALL, nationality: ' SUECIA ' })).total).toBe(1);
    expect(
      (
        await service.listPlayers({
          ...ALL,
          clubId: 1,
          position: 'Atacante',
          nationality: 'brasil',
        })
      ).total,
    ).toBe(1);
  });

  it('busca por id ou lança NotFoundError', async () => {
    const { service } = makeService();
    expect((await service.getPlayer(2)).name).toBe('Mikael Ostrand');
    await expect(service.getPlayer(99)).rejects.toBeInstanceOf(NotFoundError);
  });

  it('cria com o próximo id e exige clube existente', async () => {
    const { service } = makeService();
    expect(await service.createPlayer(NEW_PLAYER)).toEqual({ id: 6, ...NEW_PLAYER });
    await expect(service.createPlayer({ ...NEW_PLAYER, clubId: 42 })).rejects.toBeInstanceOf(
      UnprocessableError,
    );
  });

  it('atualiza só os atributos enviados', async () => {
    const { service } = makeService();
    const player = await service.updateStatistics(1, { overall: 92, pace: 89 });
    expect(player.statistics).toMatchObject({ overall: 92, pace: 89, shooting: 91 });
    expect((await service.getPlayer(1)).statistics.overall).toBe(92);
    await expect(service.updateStatistics(99, { pace: 1 })).rejects.toBeInstanceOf(NotFoundError);
  });

  it('remove e depois não encontra', async () => {
    const { service } = makeService();
    await service.deletePlayer(4);
    await expect(service.deletePlayer(4)).rejects.toBeInstanceOf(NotFoundError);
    expect((await service.listPlayers(ALL)).total).toBe(4);
  });

  it('escritas simultâneas não se perdem e uma falha não trava a fila', async () => {
    const { service } = makeService();
    const results = await Promise.allSettled([
      service.createPlayer(NEW_PLAYER),
      service.createPlayer({ ...NEW_PLAYER, clubId: 999 }),
      service.createPlayer({ ...NEW_PLAYER, name: 'Outro Nome' }),
    ]);
    expect(results.map((r) => r.status)).toEqual(['fulfilled', 'rejected', 'fulfilled']);
    expect((await service.listPlayers(ALL)).data.map((p) => p.id)).toEqual([1, 2, 3, 4, 5, 6, 7]);
  });

  it('começa vazio e o primeiro id é 1', async () => {
    const service = new LeagueService(new InMemoryLeagueRepository());
    const club = await service.createClub({ name: 'Clube Novo', city: 'Cidade', country: 'País' });
    expect(club.id).toBe(1);
  });
});

describe('LeagueService: clubes', () => {
  it('lista paginado', async () => {
    const { service } = makeService();
    const page = await service.listClubs({ page: 2, limit: 4 });
    expect(page).toMatchObject({ total: 6, page: 2 });
    expect(page.data).toHaveLength(2);
  });

  it('cria e recusa nome repetido, sem diferenciar acento', async () => {
    const { service } = makeService();
    const club = await service.createClub({
      name: 'Estrela do Cais',
      city: 'Cais',
      country: 'Itália',
    });
    expect(club.id).toBe(7);
    await expect(
      service.createClub({ name: 'DINAMO pedra branca', city: 'X', country: 'Y' }),
    ).rejects.toBeInstanceOf(ConflictError);
  });

  it('não remove clube com jogadores; remove clube vazio; 404 para inexistente', async () => {
    const { service } = makeService();
    await expect(service.deleteClub(1)).rejects.toThrow('ainda tem 2 jogador(es)');
    await service.deleteClub(5);
    expect((await service.listClubs(ALL)).total).toBe(5);
    await expect(service.deleteClub(5)).rejects.toBeInstanceOf(NotFoundError);
  });

  it('o repositório em memória devolve cópias', async () => {
    const { repository } = makeService();
    const data = await repository.load();
    data.clubs.length = 0;
    expect((await repository.load()).clubs).toHaveLength(6);
  });
});
