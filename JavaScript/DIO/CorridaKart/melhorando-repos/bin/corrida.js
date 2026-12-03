#!/usr/bin/env node
/** Casca do terminal: liga readline e process à função executar e repassa o código de saída. */
import { createInterface } from "node:readline";
import { executar } from "../src/cli.js";

const linhas = createInterface({ input: process.stdin, terminal: false })[Symbol.asyncIterator]();

const perguntar = async (texto) => {
  process.stdout.write(texto);
  const { value, done } = await linhas.next();
  return done ? null : value;
};

process.exitCode = await executar({
  argv: process.argv.slice(2),
  perguntar,
  escrever: (linha) => console.log(linha),
  avisar: (linha) => console.error(linha),
});
process.stdin.destroy();
