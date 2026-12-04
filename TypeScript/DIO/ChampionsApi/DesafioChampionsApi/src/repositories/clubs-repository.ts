import fs from "node:fs/promises";
import path from "node:path";
import { ClubModel } from "../models/club-model";

/** Caminho resolvido pela pasta do módulo, para o servidor rodar de qualquer diretório. */
const CLUBS_FILE = path.join(__dirname, "..", "data", "clubs.json");

export const findAllClubs = async (): Promise<ClubModel[]> => {
  const raw = await fs.readFile(CLUBS_FILE, "utf-8");
  return JSON.parse(raw) as ClubModel[];
};
