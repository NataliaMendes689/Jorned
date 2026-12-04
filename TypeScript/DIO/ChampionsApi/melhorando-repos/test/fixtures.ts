import { InMemoryLeagueRepository } from '../src/repositories/in-memory-league-repository.js';
import { SEED } from '../src/repositories/seed.js';
import { LeagueService } from '../src/services/league-service.js';

export const STATS = {
  overall: 80,
  pace: 81,
  shooting: 70,
  passing: 75,
  dribbling: 77,
  defending: 60,
  physical: 72,
};

export const NEW_PLAYER = {
  name: 'Ravi Monteiro',
  clubId: 6,
  nationality: 'Brasil',
  position: 'Lateral' as const,
  statistics: STATS,
};

export function makeService() {
  const repository = new InMemoryLeagueRepository(SEED);
  return { repository, service: new LeagueService(repository) };
}
