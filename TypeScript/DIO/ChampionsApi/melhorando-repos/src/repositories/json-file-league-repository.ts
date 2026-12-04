import { mkdir, readFile, rename, writeFile } from 'node:fs/promises';
import { dirname } from 'node:path';
import type { LeagueData } from '../models/league.js';
import type { LeagueRepository } from './league-repository.js';

/**
 * Persiste a liga num arquivo JSON. A escrita é atômica: grava num arquivo
 * temporário e renomeia, então uma queda no meio nunca deixa o JSON pela metade.
 * Se o arquivo ainda não existe, começa com `seed`.
 */
export class JsonFileLeagueRepository implements LeagueRepository {
  constructor(
    private readonly file: string,
    private readonly seed: LeagueData,
  ) {}

  async load(): Promise<LeagueData> {
    try {
      return JSON.parse(await readFile(this.file, 'utf-8')) as LeagueData;
    } catch (error) {
      if ((error as NodeJS.ErrnoException).code !== 'ENOENT') throw error;
      return structuredClone(this.seed);
    }
  }

  async save(data: LeagueData): Promise<void> {
    await mkdir(dirname(this.file), { recursive: true });
    const temp = `${this.file}.${String(process.pid)}.tmp`;
    await writeFile(temp, `${JSON.stringify(data, null, 2)}\n`, 'utf-8');
    await rename(temp, this.file);
  }
}
