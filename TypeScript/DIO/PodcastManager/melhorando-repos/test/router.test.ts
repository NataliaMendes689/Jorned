import { describe, expect, it } from 'vitest';
import { Router } from '../src/http/router.js';

const noop = () => undefined;

describe('Router', () => {
  const router = new Router()
    .get('/api/podcasts/:slug', noop)
    .delete('/api/podcasts/:slug/subscriptions/:id', noop)
    .post('/api/podcasts/:slug', noop)
    .on('PUT', '/api/podcasts/:slug', noop);

  it('extrai e decodifica parâmetros', () => {
    expect(router.match('DELETE', '/api/podcasts/caf%C3%A9/subscriptions/ouvinte-1')).toMatchObject(
      { kind: 'found', params: { slug: 'café', id: 'ouvinte-1' } },
    );
  });

  it('tolera barras extras e no fim', () => {
    expect(router.match('GET', '//api//podcasts/abc/')).toMatchObject({
      kind: 'found',
      params: { slug: 'abc' },
    });
  });

  it('responde 405 com os métodos aceitos quando o caminho existe', () => {
    expect(router.match('PATCH', '/api/podcasts/abc')).toEqual({
      kind: 'method-not-allowed',
      allow: ['GET', 'POST', 'PUT'],
    });
  });

  it('não casa segmentos literais diferentes, tamanhos diferentes ou escapes inválidos', () => {
    expect(router.match('GET', '/api/episodes/abc')).toEqual({ kind: 'not-found' });
    expect(router.match('GET', '/api/podcasts')).toEqual({ kind: 'not-found' });
    expect(router.match('GET', '/api/podcasts/%E0%A4%A')).toEqual({ kind: 'not-found' });
  });
});
