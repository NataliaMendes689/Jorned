import cors from "cors";
import express, { ErrorRequestHandler } from "express";
import router from "./routes";

/** JSON malformado vira 400; qualquer outro erro vira 500 sem vazar detalhes. */
const errorHandler: ErrorRequestHandler = (error, _req, res, _next) => {
  const status = (error as { status?: number }).status === 400 ? 400 : 500;
  res.status(status).json({ message: status === 400 ? "JSON inválido no corpo" : "Erro interno" });
};

/** Monta o Express sem abrir porta; o server.ts cuida do listen. */
function createApp() {
  const app = express();

  app.use(cors());
  app.use(express.json());
  app.use("/api", router);
  app.use((_req, res) => {
    res.status(404).json({ message: "Rota não encontrada" });
  });
  app.use(errorHandler);

  return app;
}

export default createApp;
