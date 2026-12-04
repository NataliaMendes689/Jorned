/** Entidades do campeonato fictício. Ids são inteiros gerados pelo repositório. */
export interface Team {
  id: number;
  name: string;
  base: string;
}

export interface Driver {
  id: number;
  name: string;
  teamId: number;
  carNumber: number;
}

export type TeamInput = Omit<Team, 'id'>;
export type DriverInput = Omit<Driver, 'id'>;

export interface Page<T> {
  data: T[];
  page: number;
  limit: number;
  total: number;
}

export interface PageQuery {
  page: number;
  limit: number;
  search?: string;
}

export interface DriverQuery extends PageQuery {
  teamId?: number;
}
