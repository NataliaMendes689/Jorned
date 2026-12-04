import { NotFoundError } from '../domain/errors.js';
import type { Clock, Subscription } from '../domain/model.js';
import type { SubscriptionRepository } from '../repositories/ports.js';
import type { CatalogService } from './catalog-service.js';

export interface SubscriptionServiceDeps {
  readonly catalog: CatalogService;
  readonly subscriptions: SubscriptionRepository;
  readonly clock: Clock;
}

/** Assinar e cancelar podcasts. Assinar de novo é idempotente e mantém a data original. */
export class SubscriptionService {
  constructor(private readonly deps: SubscriptionServiceDeps) {}

  subscribe(slug: string, subscriberId: string): { subscription: Subscription; created: boolean } {
    this.deps.catalog.requirePodcast(slug);
    const existing = this.deps.subscriptions.find(slug, subscriberId);
    if (existing) return { subscription: existing, created: false };
    const subscription: Subscription = {
      podcast: slug,
      subscriberId,
      subscribedAt: this.deps.clock().toISOString(),
    };
    this.deps.subscriptions.add(subscription);
    return { subscription, created: true };
  }

  unsubscribe(slug: string, subscriberId: string): void {
    if (!this.deps.subscriptions.remove(slug, subscriberId)) {
      throw new NotFoundError(`"${subscriberId}" não assina o podcast "${slug}".`);
    }
  }

  listForSubscriber(subscriberId: string) {
    const items = this.deps.subscriptions
      .listBySubscriber(subscriberId)
      .map((subscription) => ({
        podcast: subscription.podcast,
        subscribedAt: subscription.subscribedAt,
        feedUrl: `/api/podcasts/${subscription.podcast}/feed.rss`,
      }))
      .sort((a, b) => a.podcast.localeCompare(b.podcast));
    return { subscriberId, total: items.length, data: items };
  }
}
