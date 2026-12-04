import type { LeagueData } from '../models/league.js';
import type { LeagueRepository } from './league-repository.js';

/** Guarda cópias profundas, para que ninguém altere o estado sem passar por `save`. */
export class InMemoryLeagueRepository implements LeagueRepository {
  private data: LeagueData;

  constructor(initial: LeagueData = { clubs: [], players: [] }) {
    this.data = structuredClone(initial);
  }

  load(): Promise<LeagueData> {
    return Promise.resolve(structuredClone(this.data));
  }

  save(data: LeagueData): Promise<void> {
    this.data = structuredClone(data);
    return Promise.resolve();
  }
}
