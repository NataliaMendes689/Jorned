import { createServer, type Server } from 'node:http';
import type { AddressInfo } from 'node:net';
import { createApp, type AppOptions } from '../src/app.js';
import { createServices, type ContainerOptions } from '../src/container.js';
import type { Episode, Podcast } from '../src/domain/model.js';
import {
  InMemoryCatalogRepository,
  InMemoryPlayRepository,
  InMemorySubscriptionRepository,
  type CatalogSeed,
} from '../src/repositories/in-memory.js';

export const FIXED_NOW = new Date('2026-04-01T12:00:00.000Z');
export const MEDIA = 'https://media.test';
export const PUBLIC = 'https://api.test';

export const podcasts: Podcast[] = [
  {
    slug: 'cafe-e-codigo',
    title: 'Café & <Código>',
    description: 'Programação "sem frescura" e com café.',
    author: 'Estúdio Fictício',
    language: 'pt-br',
  },
  {
    slug: 'trilha-leve',
    title: 'Trilha Leve',
    description: 'Saúde e esporte.',
    author: 'Coletivo Trilha',
    language: 'pt-br',
  },
  {
    slug: 'sem-episodios',
    title: 'Ainda Sem Episódios',
    description: 'Podcast recém-criado.',
    author: 'Ninguém',
    language: 'pt-br',
  },
];

export const episodes: Episode[] = [
  {
    id: 'ep-1',
    podcast: 'cafe-e-codigo',
    title: 'Testes automatizados',
    description: 'Cobertura & confiança',
    videoId: 'vid-000001',
    durationSeconds: 1800,
    publishedAt: '2026-03-01T10:00:00.000Z',
    categories: ['tecnologia', 'programação'],
  },
  {
    id: 'ep-2',
    podcast: 'cafe-e-codigo',
    title: 'HTTP sem framework',
    description: 'node:http na prática',
    videoId: 'vid-000002',
    durationSeconds: 2400,
    publishedAt: '2026-03-15T10:00:00.000Z',
    categories: ['tecnologia'],
  },
  {
    id: 'ep-3',
    podcast: 'trilha-leve',
    title: 'Corrida para iniciantes',
    description: 'Primeiros 5 km',
    videoId: 'vid-000003',
    durationSeconds: 1200,
    publishedAt: '2026-03-10T10:00:00.000Z',
    categories: ['saúde', 'esporte'],
  },
  {
    id: 'ep-4',
    podcast: 'trilha-leve',
    title: 'Alongamento',
    description: 'Antes e depois do treino',
    videoId: 'vid-000004',
    durationSeconds: 900,
    publishedAt: '2026-03-10T10:00:00.000Z',
    categories: ['Saude'],
  },
];

export const seed = (): CatalogSeed => ({ podcasts: [...podcasts], episodes: [...episodes] });

/** Ids previsíveis: `new-1`, `new-2`... */
export function sequentialIds(prefix = 'new') {
  let next = 0;
  return () => `${prefix}-${String(++next)}`;
}

export function makeServices(options: ContainerOptions = {}) {
  const catalog = new InMemoryCatalogRepository(seed());
  const subscriptions = new InMemorySubscriptionRepository();
  const plays = new InMemoryPlayRepository();
  const services = createServices({
    catalog,
    subscriptions,
    plays,
    clock: () => FIXED_NOW,
    ids: sequentialIds(),
    publicBaseUrl: PUBLIC,
    mediaBaseUrl: MEDIA,
    ...options,
  });
  return { services, catalog, subscriptions, plays };
}

export interface Running {
  readonly url: string;
  readonly server: Server;
  close(): Promise<void>;
}

/** Sobe a API numa porta livre (porta 0) para testes de integração com `fetch`. */
export async function startApi(options: Partial<AppOptions> = {}): Promise<Running> {
  const server = createServer(
    createApp({ services: makeServices().services, onError: () => undefined, ...options }),
  );
  await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address() as AddressInfo;
  return {
    url: `http://127.0.0.1:${port}`,
    server,
    close: () =>
      new Promise<void>((resolve, reject) => {
        server.closeAllConnections();
        server.close((error) => {
          if (error) reject(error);
          else resolve();
        });
      }),
  };
}

export const json = (body: unknown): RequestInit => ({
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(body),
});
