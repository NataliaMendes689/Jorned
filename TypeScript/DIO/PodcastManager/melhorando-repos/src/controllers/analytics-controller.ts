import { parseAudienceQuery, parsePlay } from '../domain/validation.js';
import { readJson } from '../http/body.js';
import { sendJson } from '../http/respond.js';
import type { Context } from '../http/router.js';
import type { AnalyticsService } from '../services/analytics-service.js';

/** Rotas de audiência: registrar reprodução e consultar o relatório. */
export function analyticsController(analytics: AnalyticsService) {
  return {
    recordPlay: async (ctx: Context) => {
      const input = parsePlay(await readJson(ctx.req));
      sendJson(ctx, 201, analytics.recordPlay(String(ctx.params.id), input));
    },
    audience: (ctx: Context) => {
      sendJson(ctx, 200, analytics.audience(parseAudienceQuery(ctx.url.searchParams)));
    },
  };
}
