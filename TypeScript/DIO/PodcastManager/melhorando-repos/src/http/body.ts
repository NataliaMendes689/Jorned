import type { IncomingMessage } from 'node:http';
import { HttpError } from './problem.js';

/** Limite padrão do corpo das requisições: 16 KiB. */
export const DEFAULT_BODY_LIMIT = 16 * 1024;

const JSON_MEDIA_TYPE = /^\s*application\/json\s*(?:;|$)/i;

/**
 * Lê o corpo como JSON. Exige `Content-Type: application/json` (415), respeita o limite
 * mesmo sem `Content-Length` (413) e recusa JSON malformado (400).
 */
export async function readJson(req: IncomingMessage, limit = DEFAULT_BODY_LIMIT): Promise<unknown> {
  if (!JSON_MEDIA_TYPE.test(String(req.headers['content-type']))) {
    throw new HttpError(415, 'Tipo de mídia não suportado', 'Envie o corpo como application/json.');
  }
  const chunks: Buffer[] = [];
  let size = 0;
  for await (const chunk of req as AsyncIterable<Buffer>) {
    size += chunk.length;
    if (size <= limit) chunks.push(chunk);
  }
  if (size > limit) {
    throw new HttpError(413, 'Corpo muito grande', `O corpo aceita no máximo ${limit} bytes.`);
  }
  try {
    return JSON.parse(Buffer.concat(chunks).toString('utf8')) as unknown;
  } catch {
    throw new HttpError(400, 'JSON malformado', 'O corpo não é um JSON válido.');
  }
}
