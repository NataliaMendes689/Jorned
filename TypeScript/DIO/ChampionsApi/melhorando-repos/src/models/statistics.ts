export const STATISTIC_KEYS = [
  'overall',
  'pace',
  'shooting',
  'passing',
  'dribbling',
  'defending',
  'physical',
] as const;

/** Atributos de desempenho de um jogador, inteiros de 0 a 99. */
export type Statistics = Record<(typeof STATISTIC_KEYS)[number], number>;
