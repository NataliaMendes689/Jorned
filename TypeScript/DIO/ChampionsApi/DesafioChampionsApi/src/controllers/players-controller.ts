import { Request, Response } from "express";
import { HttpResponse } from "../models/http-response-model";
import * as service from "../services/players-service";

/** Converte o :id da rota; devolve undefined quando não é inteiro positivo. */
const parseId = (raw: string): number | undefined => {
  const id = Number(raw);
  return Number.isInteger(id) && id > 0 ? id : undefined;
};

const send = (res: Response, httpResponse: HttpResponse) => {
  if (httpResponse.body === undefined) res.status(httpResponse.statusCode).end();
  else res.status(httpResponse.statusCode).json(httpResponse.body);
};

const invalidId = (res: Response) => res.status(400).json({ message: "O id precisa ser um inteiro positivo" });

export const getPlayers = async (_req: Request, res: Response) => {
  send(res, await service.getPlayerService());
};

export const getPlayerById = async (req: Request<{ id: string }>, res: Response) => {
  const id = parseId(req.params.id);
  if (id === undefined) return void invalidId(res);
  send(res, await service.getPlayerByIdService(id));
};

export const postPlayer = async (req: Request, res: Response) => {
  send(res, await service.createPlayerService(req.body));
};

export const updatePlayer = async (req: Request<{ id: string }>, res: Response) => {
  const id = parseId(req.params.id);
  if (id === undefined) return void invalidId(res);
  send(res, await service.updatePlayerService(id, req.body));
};

export const deletePlayer = async (req: Request<{ id: string }>, res: Response) => {
  const id = parseId(req.params.id);
  if (id === undefined) return void invalidId(res);
  send(res, await service.deletePlayerService(id));
};
