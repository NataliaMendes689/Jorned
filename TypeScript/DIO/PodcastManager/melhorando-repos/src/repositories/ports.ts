import type { Episode, Play, Podcast, Subscription } from '../domain/model.js';

/** Catálogo de podcasts e episódios. Implementações: memória e arquivo JSON. */
export interface CatalogRepository {
  listPodcasts(): readonly Podcast[];
  findPodcast(slug: string): Podcast | undefined;
  listEpisodes(): readonly Episode[];
  findEpisode(id: string): Episode | undefined;
  findEpisodeByVideoId(videoId: string): Episode | undefined;
  addEpisode(episode: Episode): void;
}

/** Assinaturas de ouvintes em podcasts. `add` e `remove` dizem se algo mudou. */
export interface SubscriptionRepository {
  add(subscription: Subscription): boolean;
  remove(podcast: string, subscriberId: string): boolean;
  find(podcast: string, subscriberId: string): Subscription | undefined;
  listBySubscriber(subscriberId: string): readonly Subscription[];
  countByPodcast(podcast: string): number;
  count(): number;
}

/** Registro de reproduções, só de inclusão. */
export interface PlayRepository {
  add(play: Play): void;
  list(): readonly Play[];
}
