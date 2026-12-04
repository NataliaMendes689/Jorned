import type { AddressInfo } from "node:net";
import { buildServer } from "./app";

const server = buildServer();
const port = Number(process.env.PORT ?? 3333);

server.listen({ port, host: "0.0.0.0" }, (error) => {
  if (error) {
    server.log.error(error);
    process.exit(1);
  }
  const { port: actual } = server.server.address() as AddressInfo;
  console.log(`Servidor iniciado na porta ${actual}`);
});
