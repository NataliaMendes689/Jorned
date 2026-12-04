import fastify from "fastify";
import cors from "@fastify/cors";
import { drivers, teams } from "./data";

interface DriverParams {
  id: string;
}

/** Monta o servidor com CORS liberado e as três rotas de leitura. */
export function buildServer(logger = true) {
  const server = fastify({ logger });

  server.register(cors, { origin: "*" });

  server.get("/teams", async (_request, reply) => {
    reply.type("application/json").code(200);
    return { teams };
  });

  server.get("/drivers", async (_request, reply) => {
    reply.type("application/json").code(200);
    return { drivers };
  });

  server.get<{ Params: DriverParams }>("/drivers/:id", async (request, reply) => {
    const id = Number.parseInt(request.params.id, 10);
    const driver = drivers.find((d) => d.id === id);

    if (!driver) {
      reply.type("application/json").code(404);
      return { message: "Driver Not Found" };
    }

    reply.type("application/json").code(200);
    return { driver };
  });

  return server;
}
