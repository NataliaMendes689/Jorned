import { createHash } from 'node:crypto';
import type { Problem } from './problem.js';
import type { Context } from './router.js';

const JSON_TYPE = 'application/json; charset=utf-8';
const RSS_TYPE = 'application/rss+xml; charset=utf-8';
const PROBLEM_TYPE = 'application/problem+json; charset=utf-8';

type Headers = Readonly<Record<string, string>>;

/** Compara o `If-None-Match` com a ETag atual, aceitando lista, `*` e a forma fraca `W/`. */
export function matchesEtag(header: string | undefined, etag: string): boolean {
  if (!header) return false;
  return header.split(',').some((tag) => {
    const value = tag.trim();
    return value === '*' || value === etag || value === `W/${etag}`;
  });
}

/**
 * Envia um corpo de texto. Respostas 200 de GET levam ETag forte (SHA-1 do corpo)
 * e viram 304 sem corpo quando o cliente já tem a mesma versão.
 */
function sendBody(
  ctx: Context,
  status: number,
  body: string,
  contentType: string,
  headers: Headers,
): void {
  const cacheable = ctx.req.method === 'GET' && status === 200;
  const etag = `"${createHash('sha1').update(body).digest('base64url')}"`;
  const cacheHeaders: Headers = cacheable ? { ETag: etag, 'Cache-Control': 'no-cache' } : {};
  if (cacheable && matchesEtag(ctx.req.headers['if-none-match'], etag)) {
    ctx.res.writeHead(304, { ...cacheHeaders, ...headers });
    ctx.res.end();
    return;
  }
  ctx.res.writeHead(status, {
    'Content-Type': contentType,
    'Content-Length': Buffer.byteLength(body),
    ...cacheHeaders,
    ...headers,
  });
  ctx.res.end(body);
}

export function sendJson(ctx: Context, status: number, data: unknown, headers: Headers = {}): void {
  sendBody(ctx, status, JSON.stringify(data), JSON_TYPE, headers);
}

export function sendRss(ctx: Context, xml: string): void {
  sendBody(ctx, 200, xml, RSS_TYPE, {});
}

export function sendEmpty(ctx: Context, status: number, headers: Headers = {}): void {
  ctx.res.writeHead(status, headers);
  ctx.res.end();
}

/** Responde no formato RFC 9457, com `instance` apontando para o caminho pedido. */
export function sendProblem(ctx: Context, problem: Problem): void {
  const body = {
    type: 'about:blank',
    title: problem.title,
    status: problem.status,
    detail: problem.detail,
    instance: ctx.url.pathname,
    ...(problem.errors ? { errors: problem.errors } : {}),
  };
  sendBody(ctx, problem.status, JSON.stringify(body), PROBLEM_TYPE, problem.headers);
}
