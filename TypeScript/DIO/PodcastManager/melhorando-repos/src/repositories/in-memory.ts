import type { Episode, Play, Podcast, Subscription } from '../domain/model.js';
import type { CatalogRepository, PlayRepository, SubscriptionRepository } from './ports.js';

/** Conteúdo inicial do catálogo, no mesmo formato do arquivo `data/catalog.json`. */
export interface CatalogSeed {
  readonly podcasts: readonly Podcast[];
  readonly episodes: readonly Episode[];
}

/** Catálogo em memória, indexado por slug, id e `videoId`. */
export class InMemoryCatalogRepository implements CatalogRepository {
  readonly #podcasts = new Map<string, Podcast>();
  readonly #episodes = new Map<string, Episode>();
  readonly #byVideoId = new Map<string, Episode>();

  constructor(seed: CatalogSeed = { podcasts: [], episodes: [] }) {
    for (const podcast of seed.podcasts) this.#podcasts.set(podcast.slug, podcast);
    for (const episode of seed.episodes) this.#index(episode);
  }

  listPodcasts(): readonly Podcast[] {
    return [...this.#podcasts.values()];
  }

  findPodcast(slug: string): Podcast | undefined {
    return this.#podcasts.get(slug);
  }

  listEpisodes(): readonly Episode[] {
    return [...this.#episodes.values()];
  }

  findEpisode(id: string): Episode | undefined {
    return this.#episodes.get(id);
  }

  findEpisodeByVideoId(videoId: string): Episode | undefined {
    return this.#byVideoId.get(videoId);
  }

  addEpisode(episode: Episode): void {
    this.#index(episode);
  }

  /** Estado atual no formato do seed, usado para gravar em arquivo. */
  snapshot(): CatalogSeed {
    return { podcasts: this.listPodcasts(), episodes: this.listEpisodes() };
  }

  #index(episode: Episode): void {
    this.#episodes.set(episode.id, episode);
    this.#byVideoId.set(episode.videoId, episode);
  }
}

const key = (podcast: string, subscriberId: string) => `${podcast}\u0000${subscriberId}`;

/** Assinaturas em memória. A chave composta garante uma assinatura por par podcast/assinante. */
export class InMemorySubscriptionRepository implements SubscriptionRepository {
  readonly #items = new Map<string, Subscription>();

  add(subscription: Subscription): boolean {
    const id = key(subscription.podcast, subscription.subscriberId);
    if (this.#items.has(id)) return false;
    this.#items.set(id, subscription);
    return true;
  }

  remove(podcast: string, subscriberId: string): boolean {
    return this.#items.delete(key(podcast, subscriberId));
  }

  find(podcast: string, subscriberId: string): Subscription | undefined {
    return this.#items.get(key(podcast, subscriberId));
  }

  listBySubscriber(subscriberId: string): readonly Subscription[] {
    return [...this.#items.values()].filter((item) => item.subscriberId === subscriberId);
  }

  countByPodcast(podcast: string): number {
    return [...this.#items.values()].filter((item) => item.podcast === podcast).length;
  }

  count(): number {
    return this.#items.size;
  }
}

/** Reproduções em memória, na ordem de chegada. */
export class InMemoryPlayRepository implements PlayRepository {
  readonly #items: Play[] = [];

  add(play: Play): void {
    this.#items.push(play);
  }

  list(): readonly Play[] {
    return [...this.#items];
  }
}
