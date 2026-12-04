import { readFileSync, renameSync, writeFileSync } from 'node:fs';
import type { Episode, Podcast } from '../domain/model.js';
import { isRecord, parseNewEpisode, SLUG } from '../domain/validation.js';
import { InMemoryCatalogRepository, type CatalogSeed } from './in-memory.js';

const PODCAST_FIELDS = ['slug', 'title', 'description', 'author', 'language'] as const;

function podcastAt(item: unknown, index: number): Podcast {
  if (
    !isRecord(item) ||
    PODCAST_FIELDS.some((field) => typeof item[field] !== 'string') ||
    !SLUG.test(String(item.slug))
  ) {
    throw new Error(`catálogo inválido: podcasts[${index}]`);
  }
  const { slug, title, description, author, language } = item as unknown as Podcast;
  return { slug, title, description, author, language };
}

function episodeAt(item: unknown, index: number, podcasts: ReadonlySet<string>): Episode {
  const fail = (cause?: unknown) =>
    new Error(`catálogo inválido: episodes[${index}]`, cause ? { cause } : undefined);
  if (!isRecord(item)) throw fail();
  const { id, publishedAt, ...rest } = item;
  if (typeof id !== 'string' || id === '' || typeof publishedAt !== 'string') throw fail();
  let parsed;
  try {
    parsed = parseNewEpisode({ ...rest, publishedAt });
  } catch (error) {
    throw fail(error);
  }
  if (!podcasts.has(parsed.podcast)) throw fail();
  return { id, ...parsed, publishedAt: new Date(publishedAt).toISOString() };
}

/** Valida o JSON do catálogo com as mesmas regras do `POST /api/episodes`. */
export function parseCatalogSeed(raw: unknown): CatalogSeed {
  if (!isRecord(raw) || !Array.isArray(raw.podcasts) || !Array.isArray(raw.episodes)) {
    throw new Error('catálogo inválido: esperado { "podcasts": [], "episodes": [] }');
  }
  const podcasts = raw.podcasts.map(podcastAt);
  const slugs = new Set(podcasts.map((podcast) => podcast.slug));
  const episodes = raw.episodes.map((item: unknown, index) => episodeAt(item, index, slugs));
  rejectDuplicates(podcasts, 'podcasts', 'slug', (podcast) => podcast.slug);
  rejectDuplicates(episodes, 'episodes', 'id', (episode) => episode.id);
  rejectDuplicates(episodes, 'episodes', 'videoId', (episode) => episode.videoId);
  return { podcasts, episodes };
}

/** Recusa chaves repetidas, que o repositório em memória sobrescreveria em silêncio. */
function rejectDuplicates<T>(
  items: readonly T[],
  list: string,
  field: string,
  keyOf: (item: T) => string,
): void {
  const seen = new Set<string>();
  items.forEach((item, index) => {
    const value = keyOf(item);
    if (seen.has(value)) {
      throw new Error(`catálogo inválido: ${list}[${index}] repete o ${field} "${value}"`);
    }
    seen.add(value);
  });
}

/** Lê e valida um catálogo gravado em disco. */
export function loadCatalogFile(filePath: string): CatalogSeed {
  return parseCatalogSeed(JSON.parse(readFileSync(filePath, 'utf8')));
}

/**
 * Catálogo em memória que nasce do arquivo JSON e grava cada episódio novo de volta.
 * A escrita usa arquivo temporário + rename para não deixar o JSON pela metade.
 */
export class JsonFileCatalogRepository extends InMemoryCatalogRepository {
  constructor(readonly filePath: string) {
    super(loadCatalogFile(filePath));
  }

  override addEpisode(episode: Episode): void {
    super.addEpisode(episode);
    const temp = `${this.filePath}.tmp`;
    writeFileSync(temp, `${JSON.stringify(this.snapshot(), null, 2)}\n`, 'utf8');
    renameSync(temp, this.filePath);
  }
}
