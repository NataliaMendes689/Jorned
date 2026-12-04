import type { Clock } from '../domain/model.js';
import type { CatalogService } from './catalog-service.js';
import { element, escapeXml } from './xml.js';

export interface FeedServiceDeps {
  readonly catalog: CatalogService;
  readonly clock: Clock;
  readonly publicBaseUrl: string;
  readonly mediaBaseUrl: string;
}

const rfc822 = (iso: string) => new Date(iso).toUTCString();

/** Gera o feed RSS 2.0 de um podcast, com os episódios do mais novo para o mais antigo. */
export class FeedService {
  constructor(private readonly deps: FeedServiceDeps) {}

  buildFeed(slug: string): string {
    const podcast = this.deps.catalog.requirePodcast(slug);
    const episodes = this.deps.catalog.listEpisodes({
      podcast: slug,
      category: undefined,
      search: undefined,
      sort: 'newest',
      page: 1,
      pageSize: Number.MAX_SAFE_INTEGER,
    }).data;
    const pageUrl = `${this.deps.publicBaseUrl}/api/podcasts/${slug}`;
    const lastBuild = episodes[0]?.publishedAt ?? this.deps.clock().toISOString();

    const items = episodes.map((episode) =>
      [
        '    <item>',
        `      ${element('title', episode.title)}`,
        `      ${element('link', episode.link)}`,
        `      <guid isPermaLink="false">${escapeXml(episode.id)}</guid>`,
        `      ${element('pubDate', rfc822(episode.publishedAt))}`,
        `      ${element('description', episode.description)}`,
        ...episode.categories.map((category) => `      ${element('category', category)}`),
        `      <enclosure url="${escapeXml(`${this.deps.mediaBaseUrl}/media/${episode.videoId}.mp4`)}" length="0" type="video/mp4"/>`,
        '    </item>',
      ].join('\n'),
    );

    return [
      '<?xml version="1.0" encoding="UTF-8"?>',
      '<rss version="2.0" xmlns:atom="http://www.w3.org/2005/Atom">',
      '  <channel>',
      `    ${element('title', podcast.title)}`,
      `    ${element('link', pageUrl)}`,
      `    ${element('description', podcast.description)}`,
      `    ${element('language', podcast.language)}`,
      `    ${element('copyright', podcast.author)}`,
      `    ${element('lastBuildDate', rfc822(lastBuild))}`,
      `    ${element('generator', 'Podcast Manager')}`,
      `    <atom:link href="${escapeXml(`${pageUrl}/feed.rss`)}" rel="self" type="application/rss+xml"/>`,
      ...items,
      '  </channel>',
      '</rss>',
      '',
    ].join('\n');
  }
}
