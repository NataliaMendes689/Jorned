import type { LeagueData } from '../models/league.js';

/** Porta de persistência: o service lê e grava o estado inteiro da liga. */
export interface LeagueRepository {
  load(): Promise<LeagueData>;
  save(data: LeagueData): Promise<void>;
}
