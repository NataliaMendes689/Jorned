import { IncomingMessage, ServerResponse } from "http";

import { PodcastTransferModel } from "../models/podcast-transfer-model";
import { serviceFilterEpisodes } from "../services/filter-episodes-service";
import { serviceListEpisodes } from "../services/list-episodes-service";
import { ContentType } from "../utils/content-type";
import { StatusCode } from "../utils/status-code";

const defaultContent = { "Content-Type": ContentType.JSON };

const send = (res: ServerResponse, content: PodcastTransferModel): void => {
  res.writeHead(content.statusCode, defaultContent);
  if (content.statusCode !== StatusCode.NoContent) {
    res.write(JSON.stringify(content.body));
  }
  res.end();
};

/** `GET /api/list`: todos os episódios. */
export const getListEpisodes = async (
  _req: IncomingMessage,
  res: ServerResponse
): Promise<void> => {
  send(res, await serviceListEpisodes());
};

/** `GET /api/podcasts?p=<nome>`: episódios de um podcast. */
export const getFilterEpisodes = async (
  req: IncomingMessage,
  res: ServerResponse
): Promise<void> => {
  send(res, await serviceFilterEpisodes(req.url));
};

/** Qualquer outra rota responde 404 em JSON, em vez de deixar a conexão aberta. */
export const getRouteNotFound = async (
  _req: IncomingMessage,
  res: ServerResponse
): Promise<void> => {
  res.writeHead(StatusCode.NotFound, defaultContent);
  res.end(JSON.stringify({ message: "rota não encontrada" }));
};

/** Erro inesperado: 500 em JSON, sem detalhes internos. */
export const sendInternalError = (res: ServerResponse): void => {
  if (res.headersSent) {
    res.end();
    return;
  }
  res.writeHead(StatusCode.InternalServerError, defaultContent);
  res.end(JSON.stringify({ message: "erro interno" }));
};
