import { describe, expect, it } from 'vitest';
import { ValidationError } from '../src/domain/errors.js';
import {
  normalizeText,
  parseAudienceQuery,
  parseEpisodeQuery,
  parseNewEpisode,
  parsePlay,
  parseSubscriber,
  parseSubscriberId,
} from '../src/domain/validation.js';

const valid = {
  podcast: 'cafe-e-codigo',
  title: '  Novo episódio  ',
  videoId: 'abc_DEF-12',
  durationSeconds: 600,
  categories: [' Tecnologia ', 'tecnologia', 'Maker'],
};

function issuesOf(fn: () => unknown) {
  try {
    fn();
  } catch (error) {
    expect(error).toBeInstanceOf(ValidationError);
    return (error as ValidationError).issues;
  }
  throw new Error('esperava ValidationError');
}

describe('parseNewEpisode', () => {
  it('normaliza texto, remove categorias repetidas e usa padrões', () => {
    expect(parseNewEpisode(valid)).toEqual({
      podcast: 'cafe-e-codigo',
      title: 'Novo episódio',
      description: '',
      videoId: 'abc_DEF-12',
      durationSeconds: 600,
      publishedAt: undefined,
      categories: ['tecnologia', 'maker'],
    });
  });

  it('converte publishedAt com fuso para UTC', () => {
    const episode = parseNewEpisode({
      ...valid,
      description: 'texto',
      publishedAt: '2026-05-01T10:00-03:00',
    });
    expect(episode.publishedAt).toBe('2026-05-01T13:00:00.000Z');
    expect(parseNewEpisode({ ...valid, publishedAt: '2024-02-29T23:00:00Z' }).publishedAt).toBe(
      '2024-02-29T23:00:00.000Z',
    );
    expect(episode.description).toBe('texto');
  });

  it.each([
    [null, 'body', 'o corpo deve ser um objeto JSON'],
    [[], 'body', 'o corpo deve ser um objeto JSON'],
    ['texto', 'body', 'o corpo deve ser um objeto JSON'],
  ])('recusa corpo que não é objeto: %j', (body, field, message) => {
    expect(issuesOf(() => parseNewEpisode(body))).toEqual([{ field, message }]);
  });

  it('junta todos os erros de uma vez', () => {
    const issues = issuesOf(() =>
      parseNewEpisode({
        title: 42,
        description: 'x'.repeat(2001),
        videoId: 'curto!!',
        durationSeconds: 1.5,
        publishedAt: 'ontem',
        categories: ['ok', 'x', 7],
        extra: true,
      }),
    );
    expect(issues).toEqual([
      { field: 'extra', message: 'campo não permitido' },
      { field: 'podcast', message: 'podcast é obrigatório' },
      { field: 'title', message: 'title deve ser texto' },
      { field: 'description', message: 'description aceita no máximo 2000 caracteres' },
      { field: 'videoId', message: 'videoId aceita de 6 a 20 letras, números, _ ou -' },
      { field: 'durationSeconds', message: 'durationSeconds deve ser um inteiro entre 1 e 86400' },
      {
        field: 'publishedAt',
        message: 'publishedAt deve ser data e hora ISO 8601 com fuso, como 2026-05-01T10:00:00Z',
      },
      { field: 'categories[1]', message: 'cada categoria deve ser texto de 2 a 30 caracteres' },
      { field: 'categories[2]', message: 'cada categoria deve ser texto de 2 a 30 caracteres' },
    ]);
  });

  it.each([
    [{ title: '  ab ' }, 'title', 'title precisa de pelo menos 3 caracteres'],
    [{ title: 'x'.repeat(121) }, 'title', 'title aceita no máximo 120 caracteres'],
    [
      { podcast: 'Com Espaço' },
      'podcast',
      'podcast deve ser um slug: minúsculas, números e hífens',
    ],
    [{ videoId: '' }, 'videoId', 'videoId precisa de pelo menos 6 caracteres'],
    [
      { durationSeconds: '600' },
      'durationSeconds',
      'durationSeconds deve ser um inteiro entre 1 e 86400',
    ],
    [
      { durationSeconds: 0 },
      'durationSeconds',
      'durationSeconds deve ser um inteiro entre 1 e 86400',
    ],
    [
      { durationSeconds: 86_401 },
      'durationSeconds',
      'durationSeconds deve ser um inteiro entre 1 e 86400',
    ],
    [{ durationSeconds: undefined }, 'durationSeconds', 'durationSeconds é obrigatório'],
    [{ publishedAt: 20260501 }, 'publishedAt', expect.stringContaining('ISO 8601') as string],
    [
      { publishedAt: '2026-13-45T10:00Z' },
      'publishedAt',
      expect.stringContaining('ISO 8601') as string,
    ],
    [
      { publishedAt: '2026-02-30T10:00:00Z' },
      'publishedAt',
      expect.stringContaining('ISO 8601') as string,
    ],
    [
      { publishedAt: '2026-04-31T10:00-03:00' },
      'publishedAt',
      expect.stringContaining('ISO 8601') as string,
    ],
    [{ categories: [] }, 'categories', 'categories deve ser uma lista com 1 a 5 itens'],
    [
      { categories: ['a1', 'b2', 'c3', 'd4', 'e5', 'f6'] },
      'categories',
      'categories deve ser uma lista com 1 a 5 itens',
    ],
    [{ categories: 'tecnologia' }, 'categories', 'categories deve ser uma lista com 1 a 5 itens'],
    [
      { categories: ['x'.repeat(31)] },
      'categories[0]',
      'cada categoria deve ser texto de 2 a 30 caracteres',
    ],
  ])('recusa %j', (patch, field, message) => {
    expect(issuesOf(() => parseNewEpisode({ ...valid, ...patch }))).toEqual([{ field, message }]);
  });
});

describe('subscrições e reproduções', () => {
  it('aceita subscriberId válido e recusa os inválidos', () => {
    expect(parseSubscriber({ subscriberId: 'ouvinte-01' })).toBe('ouvinte-01');
    expect(issuesOf(() => parseSubscriber({ subscriberId: 'AB' }))).toEqual([
      { field: 'subscriberId', message: 'subscriberId precisa de pelo menos 3 caracteres' },
    ]);
    expect(issuesOf(() => parseSubscriber({ subscriberId: 'ABC' }))).toEqual([
      {
        field: 'subscriberId',
        message: 'subscriberId deve ter de 3 a 40 caracteres: minúsculas, números, _ ou -',
      },
    ]);
    expect(issuesOf(() => parseSubscriber({}))).toEqual([
      { field: 'subscriberId', message: 'subscriberId é obrigatório' },
    ]);
    expect(issuesOf(() => parseSubscriber({ subscriberId: 'x'.repeat(41) }))).toEqual([
      { field: 'subscriberId', message: 'subscriberId aceita no máximo 40 caracteres' },
    ]);
  });

  it('valida o id de assinante vindo da URL', () => {
    expect(parseSubscriberId('ouvinte_02')).toBe('ouvinte_02');
    expect(() => parseSubscriberId('-x')).toThrow(ValidationError);
    expect(parseSubscriberId(' ouvinte_02 ')).toBe('ouvinte_02');
  });

  it('secondsListened é opcional e precisa ser inteiro não negativo', () => {
    expect(parsePlay({ listenerId: 'ouvinte-01' })).toEqual({
      listenerId: 'ouvinte-01',
      secondsListened: 0,
    });
    expect(parsePlay({ listenerId: 'ouvinte-01', secondsListened: 30 }).secondsListened).toBe(30);
    expect(issuesOf(() => parsePlay({ secondsListened: 1 }))).toEqual([
      { field: 'listenerId', message: 'listenerId é obrigatório' },
    ]);
    expect(issuesOf(() => parsePlay({ listenerId: 'ouvinte-01', secondsListened: -1 }))).toEqual([
      { field: 'secondsListened', message: 'secondsListened deve ser um inteiro entre 0 e 86400' },
    ]);
  });
});

describe('parseEpisodeQuery', () => {
  it('usa padrões quando não há filtros', () => {
    expect(parseEpisodeQuery(new URLSearchParams())).toEqual({
      podcast: undefined,
      category: undefined,
      search: undefined,
      sort: 'newest',
      page: 1,
      pageSize: 10,
    });
  });

  it('lê todos os filtros e ignora valores vazios', () => {
    const params = new URLSearchParams(
      'podcast=trilha-leve&category=Saúde&q=%20corrida%20&sort=oldest&page=2&pageSize=50&outro=1',
    );
    expect(parseEpisodeQuery(params)).toEqual({
      podcast: 'trilha-leve',
      category: 'Saúde',
      search: 'corrida',
      sort: 'oldest',
      page: 2,
      pageSize: 50,
    });
    expect(parseEpisodeQuery(new URLSearchParams('q=%20%20')).search).toBeUndefined();
  });

  it('lista todos os parâmetros inválidos', () => {
    const params = new URLSearchParams(
      `podcast=Nome%20Ruim&category=${'c'.repeat(31)}&sort=popular&page=0&pageSize=abc`,
    );
    expect(issuesOf(() => parseEpisodeQuery(params))).toEqual([
      { field: 'sort', message: 'sort aceita newest ou oldest' },
      { field: 'podcast', message: 'podcast tem formato inválido' },
      { field: 'category', message: 'category aceita no máximo 30 caracteres' },
      { field: 'page', message: 'page deve ser um inteiro entre 1 e 10000' },
      { field: 'pageSize', message: 'pageSize deve ser um inteiro entre 1 e 50' },
    ]);
    expect(issuesOf(() => parseEpisodeQuery(new URLSearchParams('pageSize=51')))).toHaveLength(1);
  });
});

describe('parseAudienceQuery', () => {
  it('lê podcast e top com padrão 5', () => {
    expect(parseAudienceQuery(new URLSearchParams())).toEqual({ podcast: undefined, top: 5 });
    expect(parseAudienceQuery(new URLSearchParams('podcast=trilha-leve&top=3'))).toEqual({
      podcast: 'trilha-leve',
      top: 3,
    });
    expect(() => parseAudienceQuery(new URLSearchParams('top=21'))).toThrow(ValidationError);
  });
});

describe('normalizeText', () => {
  it('ignora acentos, maiúsculas e espaços nas pontas', () => {
    expect(normalizeText('  Saúde e AÇÃO ')).toBe('saude e acao');
  });
});
