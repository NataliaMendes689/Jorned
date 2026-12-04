import { describe, expect, it } from 'vitest';
import { ConflictError, NotFoundError, ValidationError } from '../src/domain/errors.js';
import type { EpisodeQuery } from '../src/domain/model.js';
import { InMemoryPlayRepository } from '../src/repositories/in-memory.js';
import { escapeXml } from '../src/services/xml.js';
import { FIXED_NOW, MEDIA, makeServices } from './fixtures.js';

const query = (patch: Partial<EpisodeQuery> = {}): EpisodeQuery => ({
  podcast: undefined,
  category: undefined,
  search: undefined,
  sort: 'newest',
  page: 1,
  pageSize: 10,
  ...patch,
});

const ids = (page: { data: readonly { id: string }[] }) => page.data.map((e) => e.id);

describe('CatalogService', () => {
  it('ordena do mais novo para o mais antigo, com empate decidido pelo id', () => {
    const { catalog } = makeServices().services;
    expect(ids(catalog.listEpisodes(query()))).toEqual(['ep-2', 'ep-3', 'ep-4', 'ep-1']);
    expect(ids(catalog.listEpisodes(query({ sort: 'oldest' })))).toEqual([
      'ep-1',
      'ep-4',
      'ep-3',
      'ep-2',
    ]);
  });

  it('filtra por podcast, categoria sem acento e busca no título do podcast', () => {
    const { catalog } = makeServices().services;
    expect(ids(catalog.listEpisodes(query({ podcast: 'trilha-leve' })))).toEqual(['ep-3', 'ep-4']);
    expect(ids(catalog.listEpisodes(query({ category: 'SAUDE' })))).toEqual(['ep-3', 'ep-4']);
    expect(ids(catalog.listEpisodes(query({ search: 'codigo' })))).toEqual(['ep-2', 'ep-1']);
    expect(ids(catalog.listEpisodes(query({ search: 'confiança' })))).toEqual(['ep-1']);
    expect(
      ids(catalog.listEpisodes(query({ podcast: 'cafe-e-codigo', category: 'saúde' }))),
    ).toEqual([]);
  });

  it('pagina e informa totais', () => {
    const { catalog } = makeServices().services;
    const page = catalog.listEpisodes(query({ page: 2, pageSize: 3 }));
    expect(page).toMatchObject({ page: 2, pageSize: 3, total: 4, totalPages: 2 });
    expect(ids(page)).toEqual(['ep-1']);
    expect(page.data[0]).toMatchObject({
      link: `${MEDIA}/watch?v=vid-000001`,
      cover: `${MEDIA}/thumbs/vid-000001.jpg`,
    });
  });

  it('cria episódio com id e data gerados, e recusa podcast inexistente ou videoId repetido', () => {
    const { catalog } = makeServices().services;
    const input = {
      podcast: 'sem-episodios',
      title: 'Primeiro',
      description: '',
      videoId: 'vid-novo-1',
      durationSeconds: 60,
      publishedAt: undefined,
      categories: ['geral'],
    };
    expect(catalog.createEpisode(input)).toMatchObject({
      id: 'new-1',
      publishedAt: FIXED_NOW.toISOString(),
    });
    expect(catalog.getPodcast('sem-episodios')).toMatchObject({
      episodeCount: 1,
      latestEpisodeAt: FIXED_NOW.toISOString(),
      categories: ['geral'],
    });
    expect(() => catalog.createEpisode(input)).toThrow(ConflictError);
    expect(() => catalog.createEpisode({ ...input, podcast: 'nao-existe' })).toThrow(
      ValidationError,
    );
    expect(() => catalog.getEpisode('nada')).toThrow(NotFoundError);
  });
});

describe('FeedService', () => {
  it('usa o relógio no lastBuildDate quando o podcast não tem episódios', () => {
    const { feeds } = makeServices().services;
    const xml = feeds.buildFeed('sem-episodios');
    expect(xml).toContain(`<lastBuildDate>${FIXED_NOW.toUTCString()}</lastBuildDate>`);
    expect(xml).not.toContain('<item>');
  });

  it('escapa os cinco caracteres especiais e remove caracteres proibidos', () => {
    expect(escapeXml(`a & b < c > d " e ' f\u0001\u{FFFE}`)).toBe(
      'a &amp; b &lt; c &gt; d &quot; e &apos; f',
    );
    expect(escapeXml('emoji 🎙️ ok\ttab')).toBe('emoji 🎙️ ok\ttab');
  });
});

describe('AnalyticsService', () => {
  it('relatório vazio quando não há reproduções', () => {
    const { analytics } = makeServices().services;
    expect(analytics.audience({ podcast: undefined, top: 5 })).toEqual({
      podcast: null,
      totalPlays: 0,
      uniqueListeners: 0,
      listenedSeconds: 0,
      subscribers: 0,
      topEpisodes: [],
      byCategory: [],
      generatedAt: FIXED_NOW.toISOString(),
    });
  });

  it('desempata ranking por ouvintes únicos e depois pelo nome', () => {
    const { analytics } = makeServices().services;
    const play = (episodeId: string, listenerId: string) => {
      analytics.recordPlay(episodeId, { listenerId, secondsListened: 10 });
    };
    play('ep-1', 'ana');
    play('ep-1', 'ana');
    play('ep-2', 'ana');
    play('ep-2', 'bia');
    play('ep-3', 'caio');
    play('ep-4', 'caio');
    const report = analytics.audience({ podcast: undefined, top: 3 });
    expect(report.topEpisodes.map((e) => e.id)).toEqual(['ep-2', 'ep-1', 'ep-4']);
    expect(report.byCategory.map((c) => [c.category, c.plays, c.uniqueListeners])).toEqual([
      ['tecnologia', 4, 2],
      ['programação', 2, 1],
      ['esporte', 1, 1],
      ['Saude', 1, 1],
      ['saúde', 1, 1],
    ]);
    expect(report).toMatchObject({ totalPlays: 6, uniqueListeners: 3, listenedSeconds: 60 });
  });

  it('ignora reproduções de episódios que não estão mais no catálogo', () => {
    const plays = new InMemoryPlayRepository();
    plays.add({ episodeId: 'apagado', listenerId: 'ana', secondsListened: 5, playedAt: 'x' });
    const { analytics } = makeServices({ plays }).services;
    expect(analytics.audience({ podcast: undefined, top: 5 }).totalPlays).toBe(0);
  });

  it('recusa tempo ouvido maior que a duração e episódio inexistente', () => {
    const { analytics } = makeServices().services;
    expect(() => analytics.recordPlay('ep-4', { listenerId: 'ana', secondsListened: 901 })).toThrow(
      ValidationError,
    );
    expect(() => analytics.recordPlay('nada', { listenerId: 'ana', secondsListened: 0 })).toThrow(
      NotFoundError,
    );
  });
});
