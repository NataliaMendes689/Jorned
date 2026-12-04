import fs from "fs";
import path from "path";

import { PodcastModel } from "../models/podcast-model";

/**
 * Caminho do JSON, resolvido pela pasta deste módulo e não pelo diretório atual.
 * Com `tsx`, o arquivo está ao lado (`src/repositories`). No bundle do tsup,
 * `__dirname` é `dist/` e o JSON fica em `../src/repositories`.
 */
const resolveDataPath = (): string => {
  if (process.env.PODCASTS_FILE) return process.env.PODCASTS_FILE;
  const candidates = [
    path.join(__dirname, "podcasts.json"),
    path.join(__dirname, "..", "src", "repositories", "podcasts.json"),
  ];
  return candidates.find((file) => fs.existsSync(file)) ?? candidates[0];
};

const pathData = resolveDataPath();

/** Lê o arquivo a cada chamada e, se receber um nome, filtra os episódios daquele podcast. */
export const repositoryPodcast = async (
  podcastName?: string
): Promise<PodcastModel[]> => {
  const rawData = await fs.promises.readFile(pathData, "utf-8");
  const episodes: PodcastModel[] = JSON.parse(rawData);

  if (podcastName) {
    return episodes.filter((item) => item.podcastName === podcastName);
  }

  return episodes;
};
