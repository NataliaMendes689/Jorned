import { PlayerModel } from "../models/player-model";
import { StatisticsModel } from "../models/statistics-model";
import * as PlayersRepository from "../repositories/players-repository";
import * as HttpHelper from "../utils/http-helper";

const STAT_KEYS: (keyof StatisticsModel)[] = [
  "overall", "pace", "shooting", "passing", "dribbling", "defending", "physical",
];

const isObject = (value: unknown): value is Record<string, unknown> =>
  typeof value === "object" && value !== null && !Array.isArray(value);

const isStatistics = (value: unknown): value is StatisticsModel =>
  isObject(value) && STAT_KEYS.every((key) => typeof value[key] === "number");

const isPlayer = (value: unknown): value is Omit<PlayerModel, "id"> =>
  isObject(value) &&
  ["name", "club", "nationality", "position"].every(
    (key) => typeof value[key] === "string" && (value[key] as string).trim() !== ""
  ) &&
  isStatistics(value.statistics);

const notFound = (id: number) => HttpHelper.notFound(`Jogador ${id} não encontrado`);

export const getPlayerService = async () => HttpHelper.ok(await PlayersRepository.findAllPlayers());

export const getPlayerByIdService = async (id: number) => {
  const player = await PlayersRepository.findPlayerById(id);
  return player ? HttpHelper.ok(player) : notFound(id);
};

export const createPlayerService = async (body: unknown) => {
  if (!isPlayer(body)) {
    return HttpHelper.badRequest(
      "Informe name, club, nationality, position e statistics com os 7 atributos numéricos"
    );
  }
  const { name, club, nationality, position, statistics } = body;
  return HttpHelper.created(
    await PlayersRepository.insertPlayer({ name, club, nationality, position, statistics })
  );
};

export const updatePlayerService = async (id: number, body: unknown) => {
  if (!isStatistics(body)) {
    return HttpHelper.badRequest(`Envie os 7 atributos numéricos: ${STAT_KEYS.join(", ")}`);
  }
  const statistics = Object.fromEntries(STAT_KEYS.map((key) => [key, body[key]])) as unknown as StatisticsModel;
  const player = await PlayersRepository.findAndModifyPlayer(id, statistics);
  return player ? HttpHelper.ok(player) : notFound(id);
};

export const deletePlayerService = async (id: number) =>
  (await PlayersRepository.deleteOnePlayer(id)) ? HttpHelper.noContent() : notFound(id);
