import { parseEpisodeQuery, parseNewEpisode } from '../domain/validation.js';
import { readJson } from '../http/body.js';
import { sendJson, sendRss } from '../http/respond.js';
import type { Context } from '../http/router.js';
import type { CatalogService } from '../services/catalog-service.js';
import type { FeedService } from '../services/feed-service.js';

const param = (ctx: Context, name: string) => String(ctx.params[name]);

/** Rotas do catálogo: podcasts, episódios, cadastro e feed RSS. */
export function catalogController(catalog: CatalogService, feeds: FeedService) {
  return {
    listPodcasts: (ctx: Context) => {
      const data = catalog.listPodcasts();
      sendJson(ctx, 200, { total: data.length, data });
    },
    getPodcast: (ctx: Context) => {
      sendJson(ctx, 200, catalog.getPodcast(param(ctx, 'slug')));
    },
    listPodcastEpisodes: (ctx: Context) => {
      const slug = param(ctx, 'slug');
      catalog.requirePodcast(slug);
      const query = parseEpisodeQuery(ctx.url.searchParams);
      sendJson(ctx, 200, catalog.listEpisodes({ ...query, podcast: slug }));
    },
    feed: (ctx: Context) => {
      sendRss(ctx, feeds.buildFeed(param(ctx, 'slug')));
    },
    listEpisodes: (ctx: Context) => {
      sendJson(ctx, 200, catalog.listEpisodes(parseEpisodeQuery(ctx.url.searchParams)));
    },
    getEpisode: (ctx: Context) => {
      sendJson(ctx, 200, catalog.getEpisode(param(ctx, 'id')));
    },
    createEpisode: async (ctx: Context) => {
      const episode = catalog.createEpisode(parseNewEpisode(await readJson(ctx.req)));
      sendJson(ctx, 201, episode, { Location: `/api/episodes/${episode.id}` });
    },
  };
}
