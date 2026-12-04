import type { IncomingMessage, RequestListener, ServerResponse } from 'node:http';
import type { Services } from './container.js';
import { HttpError, toProblem } from './http/problem.js';
import { sendEmpty, sendProblem } from './http/respond.js';
import type { Context } from './http/router.js';
import { buildRouter } from './routes/routes.js';

export interface AppOptions {
  readonly services: Services;
  /** Valor de `Access-Control-Allow-Origin`. Padrão `*`. */
  readonly corsOrigin?: string;
  /** Recebe os erros inesperados (500). Padrão `console.error`. */
  readonly onError?: (error: unknown) => void;
}

const ALLOWED_METHODS = 'GET, POST, DELETE, OPTIONS';

/** Interpreta o alvo da requisição. Devolve `undefined` se ele não for uma URL válida. */
function parseRequestUrl(target: string | undefined): URL | undefined {
  try {
    return new URL(String(target).replace(/^\/+/, '/'), 'http://localhost');
  } catch {
    return undefined;
  }
}

/**
 * Cria o listener do `http.createServer`: CORS, preflight, roteamento e tradução
 * de qualquer erro para Problem Details.
 */
export function createApp(options: AppOptions): RequestListener {
  const router = buildRouter(options.services);
  const corsOrigin = options.corsOrigin ?? '*';
  const onError = options.onError ?? console.error;

  const handle = async (req: IncomingMessage, res: ServerResponse): Promise<void> => {
    const url = parseRequestUrl(req.url);
    const ctx: Context = { req, res, url: url ?? new URL('http://localhost/'), params: {} };
    res.setHeader('Access-Control-Allow-Origin', corsOrigin);
    res.setHeader('Access-Control-Expose-Headers', 'ETag, Location');
    if (corsOrigin !== '*') res.setHeader('Vary', 'Origin');

    try {
      if (!url) {
        throw new HttpError(400, 'URL inválida', 'O alvo da requisição não é uma URL válida.');
      }
      if (req.method === 'OPTIONS') {
        sendEmpty(ctx, 204, {
          'Access-Control-Allow-Methods': ALLOWED_METHODS,
          'Access-Control-Allow-Headers': 'Content-Type, If-None-Match',
          'Access-Control-Max-Age': '600',
        });
        return;
      }
      const match = router.match(String(req.method), url.pathname);
      if (match.kind === 'not-found') {
        throw new HttpError(404, 'Rota não encontrada', `Nenhuma rota atende ${url.pathname}.`);
      }
      if (match.kind === 'method-not-allowed') {
        throw new HttpError(
          405,
          'Método não permitido',
          `${String(req.method)} não é aceito em ${url.pathname}.`,
          { Allow: [...match.allow, 'OPTIONS'].join(', ') },
        );
      }
      await match.handler({ ...ctx, params: match.params });
    } catch (error) {
      const problem = toProblem(error);
      if (problem.status === 500) onError(error);
      sendProblem(ctx, problem);
    }
  };

  return (req, res) => {
    void handle(req, res);
  };
}
