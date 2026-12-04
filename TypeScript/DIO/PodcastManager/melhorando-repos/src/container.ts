import { randomUUID } from 'node:crypto';
import type { Clock, IdGenerator } from './domain/model.js';
import {
  InMemoryCatalogRepository,
  InMemoryPlayRepository,
  InMemorySubscriptionRepository,
} from './repositories/in-memory.js';
import type {
  CatalogRepository,
  PlayRepository,
  SubscriptionRepository,
} from './repositories/ports.js';
import { AnalyticsService } from './services/analytics-service.js';
import { CatalogService } from './services/catalog-service.js';
import { FeedService } from './services/feed-service.js';
import { SubscriptionService } from './services/subscription-service.js';

/** Tudo é opcional: o padrão é memória, relógio real e UUID. Os testes trocam o que precisam. */
export interface ContainerOptions {
  readonly catalog?: CatalogRepository;
  readonly subscriptions?: SubscriptionRepository;
  readonly plays?: PlayRepository;
  readonly clock?: Clock;
  readonly ids?: IdGenerator;
  readonly publicBaseUrl?: string;
  readonly mediaBaseUrl?: string;
}

export interface Services {
  readonly catalog: CatalogService;
  readonly feeds: FeedService;
  readonly subscriptions: SubscriptionService;
  readonly analytics: AnalyticsService;
}

/** Monta os services com as dependências injetadas. */
export function createServices(options: ContainerOptions = {}): Services {
  const catalogRepository = options.catalog ?? new InMemoryCatalogRepository();
  const subscriptionRepository = options.subscriptions ?? new InMemorySubscriptionRepository();
  const plays = options.plays ?? new InMemoryPlayRepository();
  const clock = options.clock ?? (() => new Date());
  const ids = options.ids ?? randomUUID;
  const publicBaseUrl = options.publicBaseUrl ?? 'http://localhost:3333';
  const mediaBaseUrl = options.mediaBaseUrl ?? 'https://videos.example.com';

  const catalog = new CatalogService({
    catalog: catalogRepository,
    subscriptions: subscriptionRepository,
    clock,
    ids,
    mediaBaseUrl,
  });
  return {
    catalog,
    feeds: new FeedService({ catalog, clock, publicBaseUrl, mediaBaseUrl }),
    subscriptions: new SubscriptionService({
      catalog,
      subscriptions: subscriptionRepository,
      clock,
    }),
    analytics: new AnalyticsService({
      catalog,
      catalogRepository,
      plays,
      subscriptions: subscriptionRepository,
      clock,
    }),
  };
}
