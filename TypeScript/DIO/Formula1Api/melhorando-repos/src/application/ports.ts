/** Porta de persistência: o service só conhece esta interface, nunca a implementação. */
export interface Repository<T extends { id: number }> {
  all(): T[];
  findById(id: number): T | undefined;
  insert(data: Omit<T, 'id'>): T;
  replace(entity: T): void;
  remove(id: number): boolean;
}
