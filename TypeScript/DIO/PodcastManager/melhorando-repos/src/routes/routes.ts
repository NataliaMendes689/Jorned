import type { Services } from '../container.js';
import { analyticsController } from '../controllers/analytics-controller.js';
import { catalogController } from '../controllers/catalog-controller.js';
import { subscriptionController } from '../controllers/subscription-controller.js';
import { sendJson } from '../http/respond.js';
import { Router } from '../http/router.js';

/** Tabela de rotas da API. */
export function buildRouter(services: Services): Router {
  const catalog = catalogController(services.catalog, services.feeds);
  const subscriptions = subscriptionController(services.subscriptions);
  const analytics = analyticsController(services.analytics);

  return new Router()
    .get('/health', (ctx) => {
      sendJson(ctx, 200, { status: 'ok' });
    })
    .get('/api/podcasts', catalog.listPodcasts)
    .get('/api/podcasts/:slug', catalog.getPodcast)
    .get('/api/podcasts/:slug/episodes', catalog.listPodcastEpisodes)
    .get('/api/podcasts/:slug/feed.rss', catalog.feed)
    .post('/api/podcasts/:slug/subscriptions', subscriptions.subscribe)
    .delete('/api/podcasts/:slug/subscriptions/:subscriberId', subscriptions.unsubscribe)
    .get('/api/subscribers/:subscriberId/subscriptions', subscriptions.listForSubscriber)
    .get('/api/episodes', catalog.listEpisodes)
    .post('/api/episodes', catalog.createEpisode)
    .get('/api/episodes/:id', catalog.getEpisode)
    .post('/api/episodes/:id/plays', analytics.recordPlay)
    .get('/api/analytics/audience', analytics.audience);
}
