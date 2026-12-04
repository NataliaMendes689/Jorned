import type { Repository } from '../application/ports.js';
import type { Driver, Team } from '../domain/model.js';

/** Repositório em memória com ids sequenciais. Devolve cópias para não vazar o estado interno. */
export class InMemoryRepository<T extends { id: number }> implements Repository<T> {
  private readonly items = new Map<number, T>();
  private nextId = 1;

  constructor(seed: Omit<T, 'id'>[] = []) {
    for (const data of seed) this.insert(data);
  }

  all(): T[] {
    return [...this.items.values()].map((item) => ({ ...item }));
  }

  findById(id: number): T | undefined {
    const item = this.items.get(id);
    return item && { ...item };
  }

  insert(data: Omit<T, 'id'>): T {
    const entity = { ...data, id: this.nextId++ } as T;
    this.items.set(entity.id, entity);
    return { ...entity };
  }

  replace(entity: T): void {
    this.items.set(entity.id, { ...entity });
  }

  remove(id: number): boolean {
    return this.items.delete(id);
  }
}

/** Dados fictícios iniciais: seis equipes e quatro pilotos. */
export function seedRepositories(): { teams: Repository<Team>; drivers: Repository<Driver> } {
  const teams = new InMemoryRepository<Team>([
    { name: 'Aurora Racing', base: 'Campinas, Brasil' },
    { name: 'Vento Sul Motorsport', base: 'Porto Alegre, Brasil' },
    { name: 'Falcão Azul F1', base: 'Curitiba, Brasil' },
    { name: 'Estrela do Norte GP', base: 'Belém, Brasil' },
    { name: 'Trovão Engineering', base: 'Joinville, Brasil' },
    { name: 'Maré Alta Racing', base: 'Recife, Brasil' },
  ]);
  const drivers = new InMemoryRepository<Driver>([
    { name: 'Lia Montenegro', teamId: 1, carNumber: 7 },
    { name: 'Caio Ventura', teamId: 2, carNumber: 21 },
    { name: 'Rui Albuquerque', teamId: 3, carNumber: 33 },
    { name: 'Nina Castelo', teamId: 1, carNumber: 8 },
  ]);
  return { teams, drivers };
}
