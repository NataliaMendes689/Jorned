import { parseSubscriber, parseSubscriberId } from '../domain/validation.js';
import { readJson } from '../http/body.js';
import { sendEmpty, sendJson } from '../http/respond.js';
import type { Context } from '../http/router.js';
import type { SubscriptionService } from '../services/subscription-service.js';

const param = (ctx: Context, name: string) => String(ctx.params[name]);

/** Rotas de subscrição: assinar (201 ou 200 se já assinava), cancelar (204) e listar. */
export function subscriptionController(subscriptions: SubscriptionService) {
  return {
    subscribe: async (ctx: Context) => {
      const subscriberId = parseSubscriber(await readJson(ctx.req));
      const slug = param(ctx, 'slug');
      const { subscription, created } = subscriptions.subscribe(slug, subscriberId);
      const location = `/api/podcasts/${slug}/subscriptions/${subscriberId}`;
      sendJson(ctx, created ? 201 : 200, subscription, created ? { Location: location } : {});
    },
    unsubscribe: (ctx: Context) => {
      subscriptions.unsubscribe(param(ctx, 'slug'), param(ctx, 'subscriberId'));
      sendEmpty(ctx, 204);
    },
    listForSubscriber: (ctx: Context) => {
      const subscriberId = parseSubscriberId(param(ctx, 'subscriberId'));
      sendJson(ctx, 200, subscriptions.listForSubscriber(subscriberId));
    },
  };
}
