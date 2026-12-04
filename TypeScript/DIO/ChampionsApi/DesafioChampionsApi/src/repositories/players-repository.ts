import { PlayerModel } from "../models/player-model";
import { StatisticsModel } from "../models/statistics-model";

/** Banco em memória: some ao reiniciar o servidor, como no projeto da aula. */
const database: PlayerModel[] = [
  {
    id: 1,
    name: "Tiago Seravalle",
    club: "Atlético Vale Sereno",
    nationality: "Brasil",
    position: "Atacante",
    statistics: { overall: 90, pace: 88, shooting: 91, passing: 84, dribbling: 89, defending: 36, physical: 74 },
  },
  {
    id: 2,
    name: "Mikael Ostrand",
    club: "Real Montanha Azul",
    nationality: "Suécia",
    position: "Meio-campista",
    statistics: { overall: 87, pace: 76, shooting: 80, passing: 90, dribbling: 85, defending: 70, physical: 78 },
  },
  {
    id: 3,
    name: "Lucas Arnaut",
    club: "Sporting Ribeira Alta",
    nationality: "Portugal",
    position: "Zagueiro",
    statistics: { overall: 85, pace: 72, shooting: 45, passing: 70, dribbling: 64, defending: 88, physical: 86 },
  },
  {
    id: 4,
    name: "Iker Belaunde",
    club: "Unión Faro Norte",
    nationality: "Espanha",
    position: "Goleiro",
    statistics: { overall: 86, pace: 55, shooting: 20, passing: 68, dribbling: 40, defending: 50, physical: 80 },
  },
];

export const findAllPlayers = async (): Promise<PlayerModel[]> => database;

export const findPlayerById = async (id: number): Promise<PlayerModel | undefined> =>
  database.find((player) => player.id === id);

export const insertPlayer = async (player: Omit<PlayerModel, "id">): Promise<PlayerModel> => {
  const id = database.reduce((max, current) => Math.max(max, current.id), 0) + 1;
  const saved = { ...player, id };
  database.push(saved);
  return saved;
};

export const deleteOnePlayer = async (id: number): Promise<boolean> => {
  const index = database.findIndex((player) => player.id === id);
  if (index === -1) return false;
  database.splice(index, 1);
  return true;
};

export const findAndModifyPlayer = async (
  id: number,
  statistics: StatisticsModel
): Promise<PlayerModel | undefined> => {
  const player = database.find((current) => current.id === id);
  if (player) player.statistics = statistics;
  return player;
};
