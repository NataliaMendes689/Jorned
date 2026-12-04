import { mkdtemp, readFile, readdir, rm, writeFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { JsonFileLeagueRepository } from '../src/repositories/json-file-league-repository.js';
import { SEED } from '../src/repositories/seed.js';
import { LeagueService } from '../src/services/league-service.js';
import { NEW_PLAYER } from './fixtures.js';

let dir: string;

beforeEach(async () => {
  dir = await mkdtemp(join(tmpdir(), 'champions-'));
});
afterEach(async () => {
  await rm(dir, { recursive: true, force: true });
});

describe('JsonFileLeagueRepository', () => {
  it('sem arquivo começa pelo seed, sem alterá-lo', async () => {
    const repository = new JsonFileLeagueRepository(join(dir, 'league.json'), SEED);
    const data = await repository.load();
    data.players.length = 0;
    expect(SEED.players).toHaveLength(5);
  });

  it('grava em subpasta nova, sem deixar temporário, e outra instância lê o mesmo estado', async () => {
    const file = join(dir, 'sub', 'league.json');
    await new LeagueService(new JsonFileLeagueRepository(file, SEED)).createPlayer(NEW_PLAYER);

    expect(await readdir(join(dir, 'sub'))).toEqual(['league.json']);
    const reloaded = new LeagueService(new JsonFileLeagueRepository(file, SEED));
    expect((await reloaded.getPlayer(6)).name).toBe('Ravi Monteiro');
    expect(JSON.parse(await readFile(file, 'utf-8'))).toHaveProperty('clubs');
  });

  it('JSON corrompido propaga o erro em vez de apagar os dados', async () => {
    const file = join(dir, 'league.json');
    await writeFile(file, '{ quebrado');
    await expect(new JsonFileLeagueRepository(file, SEED).load()).rejects.toThrow(SyntaxError);
  });
});
