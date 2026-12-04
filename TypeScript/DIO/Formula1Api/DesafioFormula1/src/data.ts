/** Equipes e pilotos fictícios mantidos em memória, como no projeto de referência. */
export interface Team {
  id: number;
  name: string;
  base: string;
}

export interface Driver {
  id: number;
  name: string;
  team: string;
}

export const teams: Team[] = [
  { id: 1, name: "Aurora Racing", base: "Campinas, Brasil" },
  { id: 2, name: "Vento Sul Motorsport", base: "Porto Alegre, Brasil" },
  { id: 3, name: "Falcão Azul F1", base: "Curitiba, Brasil" },
  { id: 4, name: "Estrela do Norte GP", base: "Belém, Brasil" },
  { id: 5, name: "Trovão Engineering", base: "Joinville, Brasil" },
  { id: 6, name: "Maré Alta Racing", base: "Recife, Brasil" },
];

export const drivers: Driver[] = [
  { id: 1, name: "Lia Montenegro", team: "Aurora Racing" },
  { id: 2, name: "Caio Ventura", team: "Vento Sul Motorsport" },
  { id: 3, name: "Rui Albuquerque", team: "Falcão Azul F1" },
  { id: 4, name: "Nina Castelo", team: "Aurora Racing" },
];
