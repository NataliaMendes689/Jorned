import { connect } from 'node:net';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { createServices } from '../src/container.js';
import { InMemoryCatalogRepository } from '../src/repositories/in-memory.js';
import {
  FIXED_NOW,
  MEDIA,
  PUBLIC,
  json,
  makeServices,
  startApi,
  type Running,
} from './fixtures.js';

interface ProblemBody {
  type: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
  errors?: { field: string; message: string }[];
}

let api: Running | undefined;

async function start(options: Parameters<typeof startApi>[0] = {}) {
  api = await startApi(options);
  return api.url;
}

afterEach(async () => {
  await api?.close();
  api = undefined;
  vi.restoreAllMocks();
});

async function expectProblem(response: Response, status: number, title: string) {
  expect(response.status).toBe(status);
  expect(response.headers.get('content-type')).toBe('application/problem+json; charset=utf-8');
  const body = (await response.json()) as ProblemBody;
  expect(body).toMatchObject({ type: 'about:blank', status, title });
  return body;
}

describe('catálogo', () => {
  it('GET /health e GET /api/podcasts com CORS', async () => {
    const url = await start();
    const health = await fetch(`${url}//health`);
    expect(await health.json()).toEqual({ status: 'ok' });
    expect(health.headers.get('access-control-allow-origin')).toBe('*');
    expect(health.headers.get('access-control-expose-headers')).toBe('ETag, Location');
    expect(health.headers.get('vary')).toBeNull();

    const response = await fetch(`${url}/api/podcasts`);
    const body = (await response.json()) as { total: number; data: { slug: string }[] };
    expect(body.total).toBe(3);
    expect(body.data.map((p) => p.slug)).toEqual(['sem-episodios', 'cafe-e-codigo', 'trilha-leve']);
  });

  it('GET /api/podcasts/:slug mostra totais e 404 com Problem Details', async () => {
    const url = await start();
    const response = await fetch(`${url}/api/podcasts/trilha-leve`);
    expect(await response.json()).toEqual({
      slug: 'trilha-leve',
      title: 'Trilha Leve',
      description: 'Saúde e esporte.',
      author: 'Coletivo Trilha',
      language: 'pt-br',
      episodeCount: 2,
      categories: ['Saude', 'esporte', 'saúde'],
      latestEpisodeAt: '2026-03-10T10:00:00.000Z',
      subscriberCount: 0,
      feedUrl: '/api/podcasts/trilha-leve/feed.rss',
    });

    const missing = await expectProblem(
      await fetch(`${url}/api/podcasts/nao-existe`),
      404,
      'Recurso não encontrado',
    );
    expect(missing).toMatchObject({
      detail: 'O podcast "nao-existe" não existe.',
      instance: '/api/podcasts/nao-existe',
    });
  });

  it('GET /api/podcasts/:slug/episodes pagina dentro do podcast', async () => {
    const url = await start();
    const response = await fetch(`${url}/api/podcasts/trilha-leve/episodes?pageSize=1&page=2`);
    expect(await response.json()).toMatchObject({
      page: 2,
      pageSize: 1,
      total: 2,
      totalPages: 2,
      data: [{ id: 'ep-4' }],
    });
    await expectProblem(
      await fetch(`${url}/api/podcasts/nada/episodes`),
      404,
      'Recurso não encontrado',
    );
    await expectProblem(
      await fetch(`${url}/api/podcasts/trilha-leve/episodes?page=0`),
      400,
      'Dados inválidos',
    );
  });

  it('GET /api/episodes combina filtros e valida a query', async () => {
    const url = await start();
    const response = await fetch(`${url}/api/episodes?category=saude&q=corrida`);
    const page = (await response.json()) as { data: { id: string; link: string }[] };
    expect(page.data.map((e) => e.id)).toEqual(['ep-3']);
    expect(page.data[0]?.link).toBe(`${MEDIA}/watch?v=vid-000003`);

    const invalid = await expectProblem(
      await fetch(`${url}/api/episodes?sort=popular&pageSize=0`),
      400,
      'Dados inválidos',
    );
    expect(invalid.errors?.map((e) => e.field)).toEqual(['sort', 'pageSize']);
  });

  it('GET /api/episodes/:id e 404', async () => {
    const url = await start();
    expect(await (await fetch(`${url}/api/episodes/ep-2`)).json()).toMatchObject({
      id: 'ep-2',
      cover: `${MEDIA}/thumbs/vid-000002.jpg`,
    });
    await expectProblem(await fetch(`${url}/api/episodes/ep-99`), 404, 'Recurso não encontrado');
  });

  it('ETag forte e 304 com If-None-Match (lista, * e forma fraca)', async () => {
    const url = await start();
    const first = await fetch(`${url}/api/episodes`);
    const etag = first.headers.get('etag')!;
    expect(etag).toMatch(/^"[\w-]+"$/);
    expect(first.headers.get('cache-control')).toBe('no-cache');

    for (const header of [etag, `"outra", W/${etag}`, '*']) {
      const cached = await fetch(`${url}/api/episodes`, { headers: { 'If-None-Match': header } });
      expect(cached.status).toBe(304);
      expect(cached.headers.get('etag')).toBe(etag);
      expect(await cached.text()).toBe('');
    }
    const changed = await fetch(`${url}/api/episodes`, { headers: { 'If-None-Match': '"velha"' } });
    expect(changed.status).toBe(200);
  });
});

describe('cadastro de episódios', () => {
  const novo = {
    podcast: 'cafe-e-codigo',
    title: 'Roteador próprio',
    videoId: 'vid-novo-01',
    durationSeconds: 1500,
    publishedAt: '2026-03-20T10:00:00Z',
    categories: ['Tecnologia'],
  };

  it('POST /api/episodes cria com 201 e Location, depois 409 para videoId repetido', async () => {
    const url = await start();
    const created = await fetch(`${url}/api/episodes`, json(novo));
    expect(created.status).toBe(201);
    expect(created.headers.get('location')).toBe('/api/episodes/new-1');
    expect(created.headers.get('etag')).toBeNull();
    expect(await created.json()).toMatchObject({
      id: 'new-1',
      categories: ['tecnologia'],
      publishedAt: '2026-03-20T10:00:00.000Z',
    });

    const list = await fetch(`${url}/api/episodes?podcast=cafe-e-codigo`);
    expect(((await list.json()) as { data: { id: string }[] }).data[0]?.id).toBe('new-1');

    const conflict = await expectProblem(
      await fetch(`${url}/api/episodes`, json(novo)),
      409,
      'Conflito',
    );
    expect(conflict.detail).toContain('vid-novo-01');
  });

  it('400 com a lista de campos e podcast inexistente', async () => {
    const url = await start();
    const invalid = await expectProblem(
      await fetch(`${url}/api/episodes`, json({ title: 'x' })),
      400,
      'Dados inválidos',
    );
    expect(invalid.errors?.map((e) => e.field)).toEqual([
      'podcast',
      'title',
      'videoId',
      'durationSeconds',
      'categories',
    ]);
    const unknown = await expectProblem(
      await fetch(`${url}/api/episodes`, json({ ...novo, podcast: 'nao-existe' })),
      400,
      'Dados inválidos',
    );
    expect(unknown.errors).toEqual([{ field: 'podcast', message: 'podcast não encontrado' }]);
  });

  it('415 sem JSON, 400 para JSON malformado e 413 acima de 16 KiB', async () => {
    const url = await start();
    await expectProblem(
      await fetch(`${url}/api/episodes`, { method: 'POST', body: 'texto' }),
      415,
      'Tipo de mídia não suportado',
    );
    await expectProblem(
      await fetch(`${url}/api/episodes`, { method: 'POST', body: new Uint8Array([1]) }),
      415,
      'Tipo de mídia não suportado',
    );
    await expectProblem(
      await fetch(`${url}/api/episodes`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json; charset=utf-8' },
        body: '{"title":',
      }),
      400,
      'JSON malformado',
    );
    const chunk = new TextEncoder().encode(`"${'x'.repeat(9000)}"`);
    const stream = new ReadableStream<Uint8Array>({
      start(controller) {
        controller.enqueue(chunk);
        controller.enqueue(chunk);
        controller.close();
      },
    });
    const tooLarge = await fetch(`${url}/api/episodes`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: stream,
      duplex: 'half',
    } as RequestInit);
    await expectProblem(tooLarge, 413, 'Corpo muito grande');
  });
});

describe('feed RSS', () => {
  it('GET /api/podcasts/:slug/feed.rss gera RSS 2.0 escapado, com ETag', async () => {
    const url = await start();
    const response = await fetch(`${url}/api/podcasts/cafe-e-codigo/feed.rss`);
    expect(response.status).toBe(200);
    expect(response.headers.get('content-type')).toBe('application/rss+xml; charset=utf-8');
    const xml = await response.text();
    expect(xml.startsWith('<?xml version="1.0" encoding="UTF-8"?>\n<rss version="2.0"')).toBe(true);
    expect(xml).toContain('<title>Café &amp; &lt;Código&gt;</title>');
    expect(xml).toContain(
      '<description>Programação &quot;sem frescura&quot; e com café.</description>',
    );
    expect(xml).toContain(
      `<atom:link href="${PUBLIC}/api/podcasts/cafe-e-codigo/feed.rss" rel="self" type="application/rss+xml"/>`,
    );
    expect(xml).toContain('<lastBuildDate>Sun, 15 Mar 2026 10:00:00 GMT</lastBuildDate>');
    expect(xml.match(/<item>/g)).toHaveLength(2);
    expect(xml.indexOf('HTTP sem framework')).toBeLessThan(xml.indexOf('Testes automatizados'));
    expect(xml).toContain('<guid isPermaLink="false">ep-1</guid>');
    expect(xml).toContain('<description>Cobertura &amp; confiança</description>');
    expect(xml).toContain('<category>programação</category>');
    expect(xml).toContain(
      `<enclosure url="${MEDIA}/media/vid-000001.mp4" length="0" type="video/mp4"/>`,
    );

    const etag = response.headers.get('etag')!;
    const cached = await fetch(`${url}/api/podcasts/cafe-e-codigo/feed.rss`, {
      headers: { 'If-None-Match': etag },
    });
    expect(cached.status).toBe(304);
    await expectProblem(
      await fetch(`${url}/api/podcasts/nada/feed.rss`),
      404,
      'Recurso não encontrado',
    );
  });
});

describe('subscrições', () => {
  it('assina (201), repete (200), lista, cancela (204) e cancela de novo (404)', async () => {
    const url = await start();
    const path = `${url}/api/podcasts/trilha-leve/subscriptions`;
    const created = await fetch(path, json({ subscriberId: 'ana-01' }));
    expect(created.status).toBe(201);
    expect(created.headers.get('location')).toBe('/api/podcasts/trilha-leve/subscriptions/ana-01');
    expect(await created.json()).toEqual({
      podcast: 'trilha-leve',
      subscriberId: 'ana-01',
      subscribedAt: FIXED_NOW.toISOString(),
    });

    const again = await fetch(path, json({ subscriberId: 'ana-01' }));
    expect(again.status).toBe(200);
    expect(again.headers.get('location')).toBeNull();
    await fetch(
      `${url}/api/podcasts/cafe-e-codigo/subscriptions`,
      json({ subscriberId: 'ana-01' }),
    );

    const list = await fetch(`${url}/api/subscribers/ana-01/subscriptions`);
    expect(await list.json()).toEqual({
      subscriberId: 'ana-01',
      total: 2,
      data: [
        {
          podcast: 'cafe-e-codigo',
          subscribedAt: FIXED_NOW.toISOString(),
          feedUrl: '/api/podcasts/cafe-e-codigo/feed.rss',
        },
        {
          podcast: 'trilha-leve',
          subscribedAt: FIXED_NOW.toISOString(),
          feedUrl: '/api/podcasts/trilha-leve/feed.rss',
        },
      ],
    });
    const podcast = (await (await fetch(`${url}/api/podcasts/trilha-leve`)).json()) as {
      subscriberCount: number;
    };
    expect(podcast.subscriberCount).toBe(1);

    const removed = await fetch(`${path}/ana-01`, { method: 'DELETE' });
    expect(removed.status).toBe(204);
    expect(await removed.text()).toBe('');
    await expectProblem(
      await fetch(`${path}/ana-01`, { method: 'DELETE' }),
      404,
      'Recurso não encontrado',
    );
  });

  it('valida assinante e podcast', async () => {
    const url = await start();
    await expectProblem(
      await fetch(`${url}/api/podcasts/trilha-leve/subscriptions`, json({ subscriberId: 'A' })),
      400,
      'Dados inválidos',
    );
    await expectProblem(
      await fetch(`${url}/api/podcasts/nada/subscriptions`, json({ subscriberId: 'ana-01' })),
      404,
      'Recurso não encontrado',
    );
    await expectProblem(
      await fetch(`${url}/api/subscribers/X/subscriptions`),
      400,
      'Dados inválidos',
    );
  });
});

describe('audiência', () => {
  it('registra reproduções e gera o relatório geral e por podcast', async () => {
    const url = await start();
    const play = (id: string, listenerId: string, secondsListened: number) =>
      fetch(`${url}/api/episodes/${id}/plays`, json({ listenerId, secondsListened }));

    const first = await play('ep-1', 'ana-01', 600);
    expect(first.status).toBe(201);
    expect(await first.json()).toEqual({
      episodeId: 'ep-1',
      listenerId: 'ana-01',
      secondsListened: 600,
      playedAt: FIXED_NOW.toISOString(),
    });
    await play('ep-1', 'bia-02', 1800);
    await play('ep-3', 'ana-01', 300);
    await fetch(`${url}/api/podcasts/trilha-leve/subscriptions`, json({ subscriberId: 'ana-01' }));

    const overall = (await (await fetch(`${url}/api/analytics/audience?top=1`)).json()) as unknown;
    expect(overall).toEqual({
      podcast: null,
      totalPlays: 3,
      uniqueListeners: 2,
      listenedSeconds: 2700,
      subscribers: 1,
      topEpisodes: [
        {
          title: 'Testes automatizados',
          id: 'ep-1',
          podcast: 'cafe-e-codigo',
          plays: 2,
          uniqueListeners: 2,
          listenedSeconds: 2400,
        },
      ],
      byCategory: [
        { category: 'programação', plays: 2, uniqueListeners: 2, listenedSeconds: 2400 },
        { category: 'tecnologia', plays: 2, uniqueListeners: 2, listenedSeconds: 2400 },
        { category: 'esporte', plays: 1, uniqueListeners: 1, listenedSeconds: 300 },
        { category: 'saúde', plays: 1, uniqueListeners: 1, listenedSeconds: 300 },
      ],
      generatedAt: FIXED_NOW.toISOString(),
    });

    const trilha = (await (
      await fetch(`${url}/api/analytics/audience?podcast=trilha-leve`)
    ).json()) as { podcast: string; totalPlays: number; subscribers: number };
    expect(trilha).toMatchObject({ podcast: 'trilha-leve', totalPlays: 1, subscribers: 1 });
  });

  it('valida reprodução e filtros do relatório', async () => {
    const url = await start();
    const tooLong = await expectProblem(
      await fetch(
        `${url}/api/episodes/ep-4/plays`,
        json({ listenerId: 'ana-01', secondsListened: 901 }),
      ),
      400,
      'Dados inválidos',
    );
    expect(tooLong.errors?.[0]?.message).toBe(
      'secondsListened não pode passar da duração do episódio (900 s)',
    );
    await expectProblem(
      await fetch(`${url}/api/episodes/nada/plays`, json({ listenerId: 'ana-01' })),
      404,
      'Recurso não encontrado',
    );
    await expectProblem(await fetch(`${url}/api/analytics/audience?top=0`), 400, 'Dados inválidos');
    await expectProblem(
      await fetch(`${url}/api/analytics/audience?podcast=nada`),
      404,
      'Recurso não encontrado',
    );
  });
});

describe('protocolo', () => {
  it('404 para rota desconhecida e 405 com Allow', async () => {
    const url = await start();
    const missing = await expectProblem(await fetch(`${url}/api/nada`), 404, 'Rota não encontrada');
    expect(missing.detail).toBe('Nenhuma rota atende /api/nada.');

    const notAllowed = await fetch(`${url}/api/episodes`, { method: 'PUT' });
    expect(notAllowed.headers.get('allow')).toBe('GET, POST, OPTIONS');
    const body = await expectProblem(notAllowed, 405, 'Método não permitido');
    expect(body.detail).toBe('PUT não é aceito em /api/episodes.');
  });

  it('URL inválida responde 400 e não derruba o servidor', async () => {
    const url = await start();
    const { port } = new URL(url);
    const raw = await new Promise<string>((resolve, reject) => {
      const socket = connect(Number(port), '127.0.0.1', () => {
        socket.write(
          'GET http://[invalida/x HTTP/1.1\r\nHost: api.test\r\nConnection: close\r\n\r\n',
        );
      });
      let data = '';
      socket.on('data', (chunk: Buffer) => (data += chunk.toString('utf8')));
      socket.on('end', () => {
        resolve(data);
      });
      socket.on('error', reject);
    });
    expect(raw).toMatch(/^HTTP\/1\.1 400 /);
    expect(raw).toContain('"title":"URL inválida"');
    expect(raw).toContain('"instance":"/"');
    expect((await fetch(`${url}/health`)).status).toBe(200);
  });

  it('OPTIONS responde o preflight de CORS com a origem configurada', async () => {
    const url = await start({ corsOrigin: 'https://app.test' });
    const response = await fetch(`${url}/api/episodes`, { method: 'OPTIONS' });
    expect(response.status).toBe(204);
    expect(Object.fromEntries(response.headers)).toMatchObject({
      'access-control-allow-origin': 'https://app.test',
      'access-control-allow-methods': 'GET, POST, DELETE, OPTIONS',
      'access-control-allow-headers': 'Content-Type, If-None-Match',
      'access-control-max-age': '600',
      vary: 'Origin',
    });
  });

  it('erro inesperado vira 500 sem vazar a mensagem e chega ao onError', async () => {
    const catalog = new InMemoryCatalogRepository();
    vi.spyOn(catalog, 'listPodcasts').mockImplementation(() => {
      throw new Error('disco cheio');
    });
    const onError = vi.fn();
    const url = await start({ services: makeServices({ catalog }).services, onError });
    const body = await expectProblem(await fetch(`${url}/api/podcasts`), 500, 'Erro interno');
    expect(JSON.stringify(body)).not.toContain('disco cheio');
    expect(onError).toHaveBeenCalledWith(expect.objectContaining({ message: 'disco cheio' }));
  });

  it('sem onError, o erro inesperado vai para console.error', async () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    const catalog = new InMemoryCatalogRepository();
    vi.spyOn(catalog, 'listPodcasts').mockImplementation(() => {
      throw new Error('falha');
    });
    const { createApp } = await import('../src/app.js');
    const { createServer } = await import('node:http');
    const server = createServer(createApp({ services: makeServices({ catalog }).services }));
    await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve));
    const { port } = server.address() as { port: number };
    const response = await fetch(`http://127.0.0.1:${port}/api/podcasts`);
    expect(response.status).toBe(500);
    expect(spy).toHaveBeenCalledOnce();
    server.closeAllConnections();
    await new Promise((resolve) => server.close(resolve));
  });

  it('createServices funciona só com os padrões (memória, relógio real e UUID)', () => {
    const services = createServices();
    expect(services.catalog.listPodcasts()).toEqual([]);
    const report = services.analytics.audience({ podcast: undefined, top: 5 });
    expect(Number.isNaN(Date.parse(report.generatedAt))).toBe(false);
  });
});
