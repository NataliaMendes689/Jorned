import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { afterEach, describe, expect, it } from 'vitest';
import { ValidationError } from '../src/domain/errors.js';
import {
  InMemoryCatalogRepository,
  InMemoryPlayRepository,
  InMemorySubscriptionRepository,
} from '../src/repositories/in-memory.js';
import {
  JsonFileCatalogRepository,
  loadCatalogFile,
  parseCatalogSeed,
} from '../src/repositories/json-file.js';
import { episodes, podcasts, seed } from './fixtures.js';

describe('repositórios em memória', () => {
  it('catálogo começa vazio por padrão e indexa por id e videoId', () => {
    const repo = new InMemoryCatalogRepository();
    expect(repo.listPodcasts()).toEqual([]);
    repo.addEpisode(episodes[0]!);
    expect(repo.findEpisode('ep-1')).toBe(episodes[0]);
    expect(repo.findEpisodeByVideoId('vid-000001')).toBe(episodes[0]);
    expect(repo.findEpisode('nada')).toBeUndefined();
    expect(repo.snapshot()).toEqual({ podcasts: [], episodes: [episodes[0]] });
  });

  it('assinatura é única por par podcast/assinante', () => {
    const repo = new InMemorySubscriptionRepository();
    const subscription = { podcast: 'a', subscriberId: 'x', subscribedAt: 't' };
    expect(repo.add(subscription)).toBe(true);
    expect(repo.add({ ...subscription, subscribedAt: 'outro' })).toBe(false);
    expect(repo.add({ podcast: 'b', subscriberId: 'x', subscribedAt: 't' })).toBe(true);
    expect(repo.count()).toBe(2);
    expect(repo.countByPodcast('a')).toBe(1);
    expect(repo.listBySubscriber('x')).toHaveLength(2);
    expect(repo.find('a', 'x')).toBe(subscription);
    expect(repo.remove('a', 'x')).toBe(true);
    expect(repo.remove('a', 'x')).toBe(false);
  });

  it('reproduções devolvem uma cópia da lista', () => {
    const repo = new InMemoryPlayRepository();
    const play = { episodeId: 'ep-1', listenerId: 'x', secondsListened: 1, playedAt: 't' };
    repo.add(play);
    const list = repo.list();
    repo.add(play);
    expect(list).toHaveLength(1);
    expect(repo.list()).toHaveLength(2);
  });
});

describe('catálogo em arquivo JSON', () => {
  let dir: string | undefined;
  afterEach(() => {
    if (dir) rmSync(dir, { recursive: true, force: true });
    dir = undefined;
  });

  it('o arquivo distribuído em data/ é válido', () => {
    const bundled = fileURLToPath(new URL('../data/catalog.json', import.meta.url));
    const catalog = loadCatalogFile(bundled);
    expect(catalog.podcasts).toHaveLength(4);
    expect(catalog.episodes).toHaveLength(8);
  });

  it('carrega o arquivo e grava episódios novos de volta', () => {
    dir = mkdtempSync(join(tmpdir(), 'podcast-'));
    const file = join(dir, 'catalog.json');
    writeFileSync(file, JSON.stringify(seed()));
    const repo = new JsonFileCatalogRepository(file);
    expect(repo.listEpisodes()).toHaveLength(4);

    repo.addEpisode({ ...episodes[0]!, id: 'ep-9', videoId: 'vid-000009' });
    const saved = parseCatalogSeed(JSON.parse(readFileSync(file, 'utf8')));
    expect(saved.episodes.map((episode) => episode.id)).toContain('ep-9');
    expect(new JsonFileCatalogRepository(file).findEpisodeByVideoId('vid-000009')?.id).toBe('ep-9');
  });

  const base = () => JSON.parse(JSON.stringify(seed())) as Record<string, unknown[]>;

  it.each([
    ['não é objeto', [], 'catálogo inválido: esperado { "podcasts": [], "episodes": [] }'],
    ['sem episodes', { podcasts: [] }, 'catálogo inválido: esperado'],
    ['sem podcasts', { episodes: [] }, 'catálogo inválido: esperado'],
    ['podcast não é objeto', { podcasts: ['x'], episodes: [] }, 'podcasts[0]'],
    [
      'podcast sem campo',
      { podcasts: [{ ...podcasts[0], author: 1 }], episodes: [] },
      'podcasts[0]',
    ],
    [
      'slug inválido',
      { podcasts: [{ ...podcasts[0], slug: 'Ruim' }], episodes: [] },
      'podcasts[0]',
    ],
    ['episódio não é objeto', { ...base(), episodes: [null] }, 'episodes[0]'],
    ['episódio sem id', { ...base(), episodes: [{ ...episodes[0], id: '' }] }, 'episodes[0]'],
    ['id não é texto', { ...base(), episodes: [{ ...episodes[0], id: 1 }] }, 'episodes[0]'],
    [
      'episódio sem data',
      { ...base(), episodes: [{ ...episodes[0], publishedAt: undefined }] },
      'episodes[0]',
    ],
    ['episódio inválido', { ...base(), episodes: [{ ...episodes[0], title: '' }] }, 'episodes[0]'],
    [
      'podcast inexistente',
      { ...base(), episodes: [{ ...episodes[0], podcast: 'outro' }] },
      'episodes[0]',
    ],
    [
      'slug repetido',
      { podcasts: [podcasts[0], podcasts[0]], episodes: [] },
      'podcasts[1] repete o slug "cafe-e-codigo"',
    ],
    [
      'id de episódio repetido',
      { ...base(), episodes: [episodes[0], { ...episodes[1], id: episodes[0]!.id }] },
      `episodes[1] repete o id "${episodes[0]!.id}"`,
    ],
    [
      'videoId repetido',
      { ...base(), episodes: [episodes[0], { ...episodes[1], videoId: episodes[0]!.videoId }] },
      `episodes[1] repete o videoId "${episodes[0]!.videoId}"`,
    ],
  ])('recusa catálogo com %s', (_name, raw, message) => {
    expect(() => parseCatalogSeed(raw)).toThrow(message);
  });

  it('guarda a causa quando o episódio falha na validação', () => {
    const raw = { ...base(), episodes: [{ ...episodes[0], title: '' }] };
    let thrown: unknown;
    try {
      parseCatalogSeed(raw);
    } catch (error) {
      thrown = error;
    }
    expect((thrown as Error).cause).toBeInstanceOf(ValidationError);
  });
});
