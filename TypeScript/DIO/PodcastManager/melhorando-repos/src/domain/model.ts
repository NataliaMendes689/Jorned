/** Programa de podcast. O `slug` é o identificador público usado nas rotas. */
export interface Podcast {
  readonly slug: string;
  readonly title: string;
  readonly description: string;
  readonly author: string;
  readonly language: string;
}

/** Episódio publicado em vídeo. `publishedAt` é ISO 8601 em UTC. */
export interface Episode {
  readonly id: string;
  readonly podcast: string;
  readonly title: string;
  readonly description: string;
  readonly videoId: string;
  readonly durationSeconds: number;
  readonly publishedAt: string;
  readonly categories: readonly string[];
}

/** Ouvinte inscrito em um podcast. */
export interface Subscription {
  readonly podcast: string;
  readonly subscriberId: string;
  readonly subscribedAt: string;
}

/** Uma reprodução de episódio, base da análise de audiência. */
export interface Play {
  readonly episodeId: string;
  readonly listenerId: string;
  readonly secondsListened: number;
  readonly playedAt: string;
}

/** Dados de um episódio novo, já validados e normalizados. */
export interface NewEpisode {
  readonly podcast: string;
  readonly title: string;
  readonly description: string;
  readonly videoId: string;
  readonly durationSeconds: number;
  readonly publishedAt: string | undefined;
  readonly categories: readonly string[];
}

export type EpisodeSort = 'newest' | 'oldest';

/** Filtros e paginação do catálogo de episódios. */
export interface EpisodeQuery {
  readonly podcast: string | undefined;
  readonly category: string | undefined;
  readonly search: string | undefined;
  readonly sort: EpisodeSort;
  readonly page: number;
  readonly pageSize: number;
}

/** Página de resultados com os totais para o cliente montar a navegação. */
export interface Page<T> {
  readonly data: readonly T[];
  readonly page: number;
  readonly pageSize: number;
  readonly total: number;
  readonly totalPages: number;
}

export type Clock = () => Date;
export type IdGenerator = () => string;
