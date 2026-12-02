import type { User } from '../domain/user.js';

export interface UserRepository {
  list(): User[];
  findById(id: string): User | undefined;
  findByEmail(email: string): User | undefined;
  save(user: User): void;
  delete(id: string): boolean;
}

export type IdGenerator = () => string;
export type Clock = () => Date;
