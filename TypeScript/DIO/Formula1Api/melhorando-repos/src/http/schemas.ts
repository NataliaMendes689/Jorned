import { Type } from 'typebox';

/** Schemas TypeBox: validam a entrada, serializam a saída e alimentam o OpenAPI. */
export const IdParams = Type.Object({ id: Type.Integer({ minimum: 1 }) });

const PageFields = {
  page: Type.Integer({ minimum: 1, default: 1 }),
  limit: Type.Integer({ minimum: 1, maximum: 50, default: 10 }),
  search: Type.Optional(Type.String({ minLength: 1, maxLength: 60 })),
};

export const TeamQuery = Type.Object(PageFields, { additionalProperties: false });
export const DriverQuery = Type.Object(
  { ...PageFields, teamId: Type.Optional(Type.Integer({ minimum: 1 })) },
  { additionalProperties: false },
);

export const TeamBody = Type.Object(
  {
    name: Type.String({ minLength: 2, maxLength: 60 }),
    base: Type.String({ minLength: 2, maxLength: 80 }),
  },
  { additionalProperties: false },
);

export const DriverBody = Type.Object(
  {
    name: Type.String({ minLength: 2, maxLength: 60 }),
    teamId: Type.Integer({ minimum: 1 }),
    carNumber: Type.Integer({ minimum: 1, maximum: 99 }),
  },
  { additionalProperties: false },
);

export const Team = Type.Object({ id: Type.Integer(), ...TeamBody.properties });
export const Driver = Type.Object({ id: Type.Integer(), ...DriverBody.properties });

const pageOf = <T extends typeof Team | typeof Driver>(item: T) =>
  Type.Object({
    data: Type.Array(item),
    page: Type.Integer(),
    limit: Type.Integer(),
    total: Type.Integer(),
  });

export const TeamPage = pageOf(Team);
export const DriverPage = pageOf(Driver);

export const Problem = Type.Object({
  type: Type.String(),
  title: Type.String(),
  status: Type.Integer(),
  detail: Type.Optional(Type.String()),
  errors: Type.Optional(Type.Array(Type.Object({ field: Type.String(), message: Type.String() }))),
});

export const Removed = Type.Null({ description: 'Removido, sem corpo' });
