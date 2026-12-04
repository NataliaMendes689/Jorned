import * as http from "http";

import {
  getFilterEpisodes,
  getListEpisodes,
  getRouteNotFound,
  sendInternalError,
} from "./controllers/podcasts-controller";
import { Routes } from "./routes/routes";
import { HttpMethod } from "./utils/http-methods";

/**
 * Roteia a requisição pelo caminho (sem query string) e pelo método HTTP.
 * Falhas inesperadas (por exemplo, JSON ilegível) viram 500 em vez de derrubar o processo.
 */
export const app = async (
  request: http.IncomingMessage,
  response: http.ServerResponse
): Promise<void> => {
  try {
    await route(request, response);
  } catch (error) {
    console.error(error);
    sendInternalError(response);
  }
};

const route = async (
  request: http.IncomingMessage,
  response: http.ServerResponse
): Promise<void> => {
  const baseUrl = request.url?.split("?")[0];

  if (request.method === HttpMethod.GET && baseUrl === Routes.LIST) {
    await getListEpisodes(request, response);
    return;
  }

  if (request.method === HttpMethod.GET && baseUrl === Routes.EPISODE) {
    await getFilterEpisodes(request, response);
    return;
  }

  await getRouteNotFound(request, response);
};
