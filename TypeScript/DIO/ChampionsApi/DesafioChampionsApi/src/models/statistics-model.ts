/** Atributos de desempenho de um jogador, de 0 a 99. */
export interface StatisticsModel {
  overall: number;
  pace: number;
  shooting: number;
  passing: number;
  dribbling: number;
  defending: number;
  physical: number;
}
