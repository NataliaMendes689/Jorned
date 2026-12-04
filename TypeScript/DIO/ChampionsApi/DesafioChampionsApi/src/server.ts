import createApp from "./app";

const port = Number(process.env.PORT ?? 3333);

const server = createApp().listen(port, () => {
  const address = server.address();
  const actual = typeof address === "object" && address ? address.port : port;
  console.log(`Servidor rodando em http://localhost:${actual} (porta ${actual})`);
});
