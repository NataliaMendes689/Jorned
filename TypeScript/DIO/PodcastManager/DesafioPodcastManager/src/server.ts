import * as http from "http";
import { AddressInfo } from "net";
import { app } from "./app";

const port = Number(process.env.PORT ?? 3333);

const server = http.createServer(app);

server.listen(port, () => {
  const { port: realPort } = server.address() as AddressInfo;
  console.log(`servidor iniciado na porta ${realPort}`);
});
