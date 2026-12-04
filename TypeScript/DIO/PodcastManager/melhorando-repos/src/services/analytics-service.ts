import { ValidationError } from '../domain/errors.js';
import type { Clock, Episode, Play } from '../domain/model.js';
import type {
  CatalogRepository,
  PlayRepository,
  SubscriptionRepository,
} from '../repositories/ports.js';
import type { CatalogService } from './catalog-service.js';

export interface AnalyticsServiceDeps {
  readonly catalog: CatalogService;
  readonly catalogRepository: CatalogRepository;
  readonly plays: PlayRepository;
  readonly subscriptions: SubscriptionRepository;
  readonly clock: Clock;
}

interface Tally {
  plays: number;
  seconds: number;
  readonly listeners: Set<string>;
}

function tally<K>(map: Map<K, Tally>, key: K, play: Play): void {
  const entry = map.get(key) ?? { plays: 0, seconds: 0, listeners: new Set<string>() };
  entry.plays += 1;
  entry.seconds += play.secondsListened;
  entry.listeners.add(play.listenerId);
  map.set(key, entry);
}

/** Registro de reproduções e relatório de audiência. */
export class AnalyticsService {
  constructor(private readonly deps: AnalyticsServiceDeps) {}

  /** Registra uma reprodução. O tempo ouvido não pode passar da duração do episódio. */
  recordPlay(episodeId: string, input: { listenerId: string; secondsListened: number }): Play {
    const episode = this.deps.catalog.requireEpisode(episodeId);
    if (input.secondsListened > episode.durationSeconds) {
      throw new ValidationError([
        {
          field: 'secondsListened',
          message: `secondsListened não pode passar da duração do episódio (${episode.durationSeconds} s)`,
        },
      ]);
    }
    const play: Play = {
      episodeId,
      listenerId: input.listenerId,
      secondsListened: input.secondsListened,
      playedAt: this.deps.clock().toISOString(),
    };
    this.deps.plays.add(play);
    return play;
  }

  /**
   * Relatório de audiência geral ou de um podcast: total de reproduções, ouvintes únicos,
   * tempo ouvido, assinantes, episódios mais ouvidos e audiência por categoria.
   */
  audience(query: { podcast: string | undefined; top: number }) {
    if (query.podcast !== undefined) this.deps.catalog.requirePodcast(query.podcast);
    const episodes = new Map<string, Episode>(
      this.deps.catalogRepository.listEpisodes().map((episode) => [episode.id, episode]),
    );
    const overall: Tally = { plays: 0, seconds: 0, listeners: new Set() };
    const byEpisode = new Map<Episode, Tally>();
    const byCategory = new Map<string, Tally>();

    for (const play of this.deps.plays.list()) {
      const episode = episodes.get(play.episodeId);
      if (!episode) continue;
      if (query.podcast !== undefined && episode.podcast !== query.podcast) continue;
      overall.plays += 1;
      overall.seconds += play.secondsListened;
      overall.listeners.add(play.listenerId);
      tally(byEpisode, episode, play);
      for (const category of episode.categories) tally(byCategory, category, play);
    }

    const ranking = <T extends { plays: number; uniqueListeners: number; label: string }>(
      a: T,
      b: T,
    ) =>
      b.plays - a.plays || b.uniqueListeners - a.uniqueListeners || a.label.localeCompare(b.label);

    return {
      podcast: query.podcast ?? null,
      totalPlays: overall.plays,
      uniqueListeners: overall.listeners.size,
      listenedSeconds: overall.seconds,
      subscribers:
        query.podcast === undefined
          ? this.deps.subscriptions.count()
          : this.deps.subscriptions.countByPodcast(query.podcast),
      topEpisodes: [...byEpisode]
        .map(([episode, entry]) => ({
          id: episode.id,
          podcast: episode.podcast,
          label: episode.title,
          plays: entry.plays,
          uniqueListeners: entry.listeners.size,
          listenedSeconds: entry.seconds,
        }))
        .sort(ranking)
        .slice(0, query.top)
        .map(({ id, podcast, label, ...rest }) => ({ id, podcast, title: label, ...rest })),
      byCategory: [...byCategory]
        .map(([category, entry]) => ({
          label: category,
          plays: entry.plays,
          uniqueListeners: entry.listeners.size,
          listenedSeconds: entry.seconds,
        }))
        .sort(ranking)
        .map(({ label, ...rest }) => ({ category: label, ...rest })),
      generatedAt: this.deps.clock().toISOString(),
    };
  }
}
