export interface User {
  readonly id: string;
  readonly name: string;
  readonly email: string;
  readonly createdAt: string;
}

export interface NewUser {
  readonly name: string;
  readonly email: string;
}

/** E-mail é identidade: "Nath@Test.com " e "nath@test.com" são a mesma pessoa. */
export function normalizeEmail(email: string): string {
  return email.trim().toLowerCase();
}

/** Colapsa espaços repetidos para que "  Ana   Lima " seja gravado como "Ana Lima". */
export function normalizeName(name: string): string {
  return name.trim().replace(/\s+/g, ' ');
}
