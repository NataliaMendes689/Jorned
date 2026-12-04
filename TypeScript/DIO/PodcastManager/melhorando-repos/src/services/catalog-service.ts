import { ConflictError, NotFoundError, ValidationError } from '../domain/errors.js';
import type {
  Clock,
  Episode,
  EpisodeQuery,
  IdGenerator,
  NewEpisode,
  Page,
  Podcast,
} from '../domain/model.js';
import { normalizeText } from '../domain/validation.js';
import type { CatalogRepository, SubscriptionRepository } from '../repositories/ports.js';

/** Episódio como sai na API: dados gravados mais os links de mídia. */
export interface EpisodeView extends Episode {
  readonly link: string;
  readonly cover: string;
}

/** Podcast como sai na API, com números derivados do catálogo e das assinaturas. */
export interface PodcastView extends Podcast {
  readonly episodeCount: number;
  readonly categories: readonly string[];
  readonly latestEpisodeAt: string | null;
  readonly subscriberCount: number;
  readonly feedUrl: string;
}

export interface CatalogServiceDeps {
  readonly catalog: CatalogRepository;
  readonly subscriptions: SubscriptionRepository;
  readonly clock: Clock;
  readonly ids: IdGenerator;
  readonly mediaBaseUrl: string;
}

const byNewest = (a: Episode, b: Episode) =>
  b.publishedAt.localeCompare(a.publishedAt) || a.id.localeCompare(b.id);

/** Casos de uso do catálogo: listar, filtrar, paginar e cadastrar episódios. */
export class CatalogService {
  constructor(private readonly deps: CatalogServiceDeps) {}

  listPodcasts(): PodcastView[] {
    return this.deps.catalog
      .listPodcasts()
      .map((podcast) => this.#podcastView(podcast))
      .sort((a, b) => a.title.localeCompare(b.title));
  }

  getPodcast(slug: string): PodcastView {
    return this.#podcastView(this.requirePodcast(slug));
  }

  requirePodcast(slug: string): Podcast {
    const podcast = this.deps.catalog.findPodcast(slug);
    if (!podcast) throw new NotFoundError(`O podcast "${slug}" não existe.`);
    return podcast;
  }

  /** Filtros combinam com E. Categoria e busca ignoram maiúsculas e acentos. */
  listEpisodes(query: EpisodeQuery): Page<EpisodeView> {
    const titles = new Map(this.deps.catalog.listPodcasts().map((p) => [p.slug, p.title]));
    const category = query.category === undefined ? undefined : normalizeText(query.category);
    const search = query.search === undefined ? undefined : normalizeText(query.search);
    const matches = this.deps.catalog.listEpisodes().filter((episode) => {
      if (query.podcast !== undefined && episode.podcast !== query.podcast) return false;
      if (category !== undefined && !episode.categories.some((c) => normalizeText(c) === category))
        return false;
      if (search === undefined) return true;
      const haystack = `${episode.title} ${episode.description} ${String(titles.get(episode.podcast))}`;
      return normalizeText(haystack).includes(search);
    });
    matches.sort(byNewest);
    if (query.sort === 'oldest') matches.reverse();
    const start = (query.page - 1) * query.pageSize;
    return {
      data: matches.slice(start, start + query.pageSize).map((episode) => this.view(episode)),
      page: query.page,
      pageSize: query.pageSize,
      total: matches.length,
      totalPages: Math.ceil(matches.length / query.pageSize),
    };
  }

  getEpisode(id: string): EpisodeView {
    return this.view(this.requireEpisode(id));
  }

  requireEpisode(id: string): Episode {
    const episode = this.deps.catalog.findEpisode(id);
    if (!episode) throw new NotFoundError(`O episódio "${id}" não existe.`);
    return episode;
  }

  /** Cadastra um episódio. O `videoId` é único em todo o catálogo. */
  createEpisode(input: NewEpisode): EpisodeView {
    if (!this.deps.catalog.findPodcast(input.podcast)) {
      throw new ValidationError([{ field: 'podcast', message: 'podcast não encontrado' }]);
    }
    if (this.deps.catalog.findEpisodeByVideoId(input.videoId)) {
      throw new ConflictError(`Já existe um episódio com o videoId "${input.videoId}".`);
    }
    const episode: Episode = {
      id: this.deps.ids(),
      podcast: input.podcast,
      title: input.title,
      description: input.description,
      videoId: input.videoId,
      durationSeconds: input.durationSeconds,
      publishedAt: input.publishedAt ?? this.deps.clock().toISOString(),
      categories: [...input.categories],
    };
    this.deps.catalog.addEpisode(episode);
    return this.view(episode);
  }

  view(episode: Episode): EpisodeView {
    const base = this.deps.mediaBaseUrl;
    return {
      ...episode,
      link: `${base}/watch?v=${episode.videoId}`,
      cover: `${base}/thumbs/${episode.videoId}.jpg`,
    };
  }

  #podcastView(podcast: Podcast): PodcastView {
    const episodes = this.deps.catalog
      .listEpisodes()
      .filter((episode) => episode.podcast === podcast.slug)
      .sort(byNewest);
    return {
      ...podcast,
      episodeCount: episodes.length,
      categories: [...new Set(episodes.flatMap((episode) => episode.categories))].sort(),
      latestEpisodeAt: episodes[0]?.publishedAt ?? null,
      subscriberCount: this.deps.subscriptions.countByPodcast(podcast.slug),
      feedUrl: `/api/podcasts/${podcast.slug}/feed.rss`,
    };
  }
}
