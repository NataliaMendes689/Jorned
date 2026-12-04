import { PodcastTransferModel } from "../models/podcast-transfer-model";
import { repositoryPodcast } from "../repositories/podcasts-repository";
import { StatusCode } from "../utils/status-code";

/** Lista todos os episódios: 200 com a lista ou 204 se o catálogo estiver vazio. */
export const serviceListEpisodes = async (): Promise<PodcastTransferModel> => {
  const data = await repositoryPodcast();

  return {
    statusCode: data.length !== 0 ? StatusCode.OK : StatusCode.NoContent,
    body: data,
  };
};
