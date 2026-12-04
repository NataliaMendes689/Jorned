import type { Club } from './club.js';
import type { Player } from './player.js';

/** Estado completo persistido: clubes e jogadores. */
export interface LeagueData {
  clubs: Club[];
  players: Player[];
}

export interface Page<T> {
  data: T[];
  page: number;
  limit: number;
  total: number;
}
