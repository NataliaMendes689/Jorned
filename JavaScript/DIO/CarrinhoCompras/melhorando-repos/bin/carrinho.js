#!/usr/bin/env node
/** Casca do terminal: liga readline à função executar. */
import { createInterface } from "node:readline";
import { executar } from "../src/terminal.js";

const linhas = createInterface({ input: process.stdin, terminal: false })[Symbol.asyncIterator]();

await executar({
  perguntar: async (texto) => {
    process.stdout.write(texto);
    const { value, done } = await linhas.next();
    return done ? null : value;
  },
  escrever: (linha) => console.log(linha),
});
process.stdin.destroy();
