import type { Statistics } from './statistics.js';

export const POSITIONS = ['Goleiro', 'Zagueiro', 'Lateral', 'Meio-campista', 'Atacante'] as const;
export type Position = (typeof POSITIONS)[number];

/** Jogador sempre ligado a um clube existente por `clubId`. */
export interface Player {
  id: number;
  name: string;
  clubId: number;
  nationality: string;
  position: Position;
  statistics: Statistics;
}
