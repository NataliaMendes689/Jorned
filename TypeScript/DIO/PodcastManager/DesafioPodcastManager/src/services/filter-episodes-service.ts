import { PodcastTransferModel } from "../models/podcast-transfer-model";
import { repositoryPodcast } from "../repositories/podcasts-repository";
import { StatusCode } from "../utils/status-code";

/**
 * Filtra os episódios pelo nome do podcast vindo da query string `?p=<nome>`.
 * Sem `p`, não há o que filtrar e a resposta é 204.
 */
export const serviceFilterEpisodes = async (
  url: string | undefined
): Promise<PodcastTransferModel> => {
  const query = new URLSearchParams(url?.split("?")[1] ?? "");
  const podcastName = query.get("p")?.trim() ?? "";

  const data = podcastName ? await repositoryPodcast(podcastName) : [];

  return {
    statusCode: data.length !== 0 ? StatusCode.OK : StatusCode.NoContent,
    body: data,
  };
};
