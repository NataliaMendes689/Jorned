import { ValidationError, type FieldIssue } from './errors.js';
import type { EpisodeQuery, EpisodeSort, NewEpisode } from './model.js';

/** Slug de podcast: minúsculas, números e hífens simples (`papo-de-bancada`). */
export const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
/** Identificador de vídeo na plataforma de mídia (fictícia). */
export const VIDEO_ID = /^[A-Za-z0-9_-]{6,20}$/;
/** Identificador opaco de ouvinte ou assinante. */
export const ACTOR_ID = /^[a-z0-9][a-z0-9_-]{2,39}$/;
const ISO_DATE_TIME =
  /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d{1,3})?)?(?:Z|[+-]\d{2}:\d{2})$/;
const DIGITS = /^\d+$/;
const SORTS: readonly EpisodeSort[] = ['newest', 'oldest'];

/** Minúsculas e sem acentos: base das buscas e filtros que ignoram acentuação. */
export function normalizeText(value: string): string {
  return value
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim();
}

export function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

class Issues {
  readonly list: FieldIssue[] = [];

  add(field: string, message: string): void {
    this.list.push({ field, message });
  }

  throwIfAny(): void {
    if (this.list.length > 0) throw new ValidationError(this.list);
  }
}

interface TextRule {
  readonly required: boolean;
  readonly min: number;
  readonly max: number;
  readonly pattern?: { readonly regex: RegExp; readonly message: string };
}

function readText(
  body: Record<string, unknown>,
  field: string,
  issues: Issues,
  rule: TextRule,
): string | undefined {
  const raw = body[field];
  if (raw === undefined) {
    if (rule.required) issues.add(field, `${field} é obrigatório`);
    return undefined;
  }
  if (typeof raw !== 'string') {
    issues.add(field, `${field} deve ser texto`);
    return undefined;
  }
  const value = raw.trim();
  if (value.length < rule.min) {
    issues.add(field, `${field} precisa de pelo menos ${rule.min} caracteres`);
  } else if (value.length > rule.max) {
    issues.add(field, `${field} aceita no máximo ${rule.max} caracteres`);
  } else if (rule.pattern && !rule.pattern.regex.test(value)) {
    issues.add(field, rule.pattern.message);
  } else {
    return value;
  }
  return undefined;
}

function readInteger(
  body: Record<string, unknown>,
  field: string,
  issues: Issues,
  rule: { readonly required: boolean; readonly min: number; readonly max: number },
): number | undefined {
  const raw = body[field];
  if (raw === undefined) {
    if (rule.required) issues.add(field, `${field} é obrigatório`);
    return undefined;
  }
  if (!Number.isInteger(raw) || (raw as number) < rule.min || (raw as number) > rule.max) {
    issues.add(field, `${field} deve ser um inteiro entre ${rule.min} e ${rule.max}`);
    return undefined;
  }
  return raw as number;
}

/**
 * Confere se a data existe no calendário. `Date.parse` aceita `2026-02-30` e rola para
 * março, então o dia é comparado com o último dia do mês informado.
 */
function isRealDateTime(value: string): boolean {
  if (Number.isNaN(Date.parse(value))) return false;
  const year = Number(value.slice(0, 4));
  const month = Number(value.slice(5, 7));
  const day = Number(value.slice(8, 10));
  return day <= new Date(Date.UTC(year, month, 0)).getUTCDate();
}

function readDate(
  body: Record<string, unknown>,
  field: string,
  issues: Issues,
): string | undefined {
  const raw = body[field];
  if (raw === undefined) return undefined;
  if (typeof raw !== 'string' || !ISO_DATE_TIME.test(raw) || !isRealDateTime(raw)) {
    issues.add(field, `${field} deve ser data e hora ISO 8601 com fuso, como 2026-05-01T10:00:00Z`);
    return undefined;
  }
  return new Date(raw).toISOString();
}

function readCategories(body: Record<string, unknown>, issues: Issues): string[] {
  const raw = body.categories;
  if (!Array.isArray(raw) || raw.length < 1 || raw.length > 5) {
    issues.add('categories', 'categories deve ser uma lista com 1 a 5 itens');
    return [];
  }
  const categories: string[] = [];
  raw.forEach((item: unknown, index) => {
    const value = typeof item === 'string' ? item.trim().toLowerCase() : '';
    if (value.length < 2 || value.length > 30) {
      issues.add(`categories[${index}]`, 'cada categoria deve ser texto de 2 a 30 caracteres');
    } else if (!categories.includes(value)) {
      categories.push(value);
    }
  });
  return categories;
}

function requireObject(body: unknown, allowed: readonly string[], issues: Issues) {
  if (!isRecord(body)) {
    throw new ValidationError([{ field: 'body', message: 'o corpo deve ser um objeto JSON' }]);
  }
  for (const key of Object.keys(body)) {
    if (!allowed.includes(key)) issues.add(key, 'campo não permitido');
  }
  return body;
}

const EPISODE_FIELDS = [
  'podcast',
  'title',
  'description',
  'videoId',
  'durationSeconds',
  'publishedAt',
  'categories',
] as const;

/** Valida o corpo de `POST /api/episodes`, juntando todos os erros antes de recusar. */
export function parseNewEpisode(input: unknown): NewEpisode {
  const issues = new Issues();
  const body = requireObject(input, EPISODE_FIELDS, issues);
  const episode: NewEpisode = {
    podcast:
      readText(body, 'podcast', issues, {
        required: true,
        min: 1,
        max: 60,
        pattern: { regex: SLUG, message: 'podcast deve ser um slug: minúsculas, números e hífens' },
      }) ?? '',
    title: readText(body, 'title', issues, { required: true, min: 3, max: 120 }) ?? '',
    description:
      readText(body, 'description', issues, { required: false, min: 0, max: 2000 }) ?? '',
    videoId:
      readText(body, 'videoId', issues, {
        required: true,
        min: 6,
        max: 20,
        pattern: { regex: VIDEO_ID, message: 'videoId aceita de 6 a 20 letras, números, _ ou -' },
      }) ?? '',
    durationSeconds:
      readInteger(body, 'durationSeconds', issues, { required: true, min: 1, max: 86_400 }) ?? 0,
    publishedAt: readDate(body, 'publishedAt', issues),
    categories: readCategories(body, issues),
  };
  issues.throwIfAny();
  return episode;
}

const ACTOR_RULE = (field: string): TextRule => ({
  required: true,
  min: 3,
  max: 40,
  pattern: {
    regex: ACTOR_ID,
    message: `${field} deve ter de 3 a 40 caracteres: minúsculas, números, _ ou -`,
  },
});

/** Valida o corpo de `POST /api/podcasts/:slug/subscriptions`. */
export function parseSubscriber(input: unknown): string {
  const issues = new Issues();
  const body = requireObject(input, ['subscriberId'], issues);
  const subscriberId = readText(body, 'subscriberId', issues, ACTOR_RULE('subscriberId')) ?? '';
  issues.throwIfAny();
  return subscriberId;
}

/** Valida o identificador de assinante vindo do caminho da URL. */
export function parseSubscriberId(value: string): string {
  const issues = new Issues();
  const subscriberId =
    readText({ subscriberId: value }, 'subscriberId', issues, ACTOR_RULE('subscriberId')) ?? '';
  issues.throwIfAny();
  return subscriberId;
}

/** Valida o corpo de `POST /api/episodes/:id/plays`. */
export function parsePlay(input: unknown): { listenerId: string; secondsListened: number } {
  const issues = new Issues();
  const body = requireObject(input, ['listenerId', 'secondsListened'], issues);
  const play = {
    listenerId: readText(body, 'listenerId', issues, ACTOR_RULE('listenerId')) ?? '',
    secondsListened:
      readInteger(body, 'secondsListened', issues, { required: false, min: 0, max: 86_400 }) ?? 0,
  };
  issues.throwIfAny();
  return play;
}

function queryText(
  params: URLSearchParams,
  field: string,
  issues: Issues,
  max: number,
  pattern?: RegExp,
): string | undefined {
  const value = params.get(field)?.trim();
  if (!value) return undefined;
  if (value.length > max) {
    issues.add(field, `${field} aceita no máximo ${max} caracteres`);
  } else if (pattern && !pattern.test(value)) {
    issues.add(field, `${field} tem formato inválido`);
  }
  return value;
}

function queryInt(
  params: URLSearchParams,
  field: string,
  issues: Issues,
  rule: { readonly min: number; readonly max: number; readonly fallback: number },
): number {
  const raw = params.get(field);
  if (raw === null) return rule.fallback;
  const value = Number(raw);
  if (!DIGITS.test(raw) || value < rule.min || value > rule.max) {
    issues.add(field, `${field} deve ser um inteiro entre ${rule.min} e ${rule.max}`);
    return rule.fallback;
  }
  return value;
}

function isSort(value: string): value is EpisodeSort {
  return (SORTS as readonly string[]).includes(value);
}

/** Valida os filtros de `GET /api/episodes`: podcast, categoria, busca, ordem e paginação. */
export function parseEpisodeQuery(params: URLSearchParams): EpisodeQuery {
  const issues = new Issues();
  const sort = params.get('sort') ?? 'newest';
  if (!isSort(sort)) issues.add('sort', 'sort aceita newest ou oldest');
  const query: EpisodeQuery = {
    podcast: queryText(params, 'podcast', issues, 60, SLUG),
    category: queryText(params, 'category', issues, 30),
    search: queryText(params, 'q', issues, 100),
    sort: isSort(sort) ? sort : 'newest',
    page: queryInt(params, 'page', issues, { min: 1, max: 10_000, fallback: 1 }),
    pageSize: queryInt(params, 'pageSize', issues, { min: 1, max: 50, fallback: 10 }),
  };
  issues.throwIfAny();
  return query;
}

/** Valida os filtros de `GET /api/analytics/audience`. */
export function parseAudienceQuery(params: URLSearchParams): {
  podcast: string | undefined;
  top: number;
} {
  const issues = new Issues();
  const query = {
    podcast: queryText(params, 'podcast', issues, 60, SLUG),
    top: queryInt(params, 'top', issues, { min: 1, max: 20, fallback: 5 }),
  };
  issues.throwIfAny();
  return query;
}
