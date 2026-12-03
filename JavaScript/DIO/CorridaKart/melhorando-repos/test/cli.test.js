import { test } from "node:test";
import assert from "node:assert/strict";
import { executar, lerArgumentos } from "../src/cli.js";

async function rodar(argv, respostas = []) {
  const saida = [];
  const erros = [];
  const perguntas = [];
  const codigo = await executar({
    argv,
    perguntar: async (texto) => {
      perguntas.push(texto);
      return respostas.length ? respostas.shift() : null;
    },
    escrever: (linha) => saida.push(linha),
    avisar: (linha) => erros.push(linha),
  });
  return { codigo, saida: saida.join("\n"), erros: erros.join("\n"), perguntas };
}

test("escolha pelo console repete a pergunta quando a resposta é inválida", async () => {
  const r = await rodar(["--semente", "7"], ["9", "faisca", "1", "Garoa"]);
  assert.equal(r.codigo, 0);
  assert.match(r.saida, /Pilotos disponíveis:/);
  assert.match(r.saida, /"9" não está na lista/);
  assert.match(r.saida, /Faísca já está na corrida/);
  assert.match(r.saida, /Corrida entre Faísca e Garoa/);
  assert.equal(r.perguntas.length, 4);
});

test("modo por argumentos não pergunta nada e é reproduzível", async () => {
  const argv = ["--piloto1", "brasa", "--piloto2", "6", "--rodadas", "3", "--semente", "99"];
  const a = await rodar(argv);
  const b = await rodar(argv);
  assert.equal(a.codigo, 0);
  assert.equal(a.perguntas.length, 0);
  assert.doesNotMatch(a.saida, /Pilotos disponíveis/);
  assert.equal(a.saida, b.saida);
  assert.equal((a.saida.match(/🏁 Rodada/g) ?? []).length, 3);
});

test("entrada encerrada devolve código 1", async () => {
  assert.equal((await rodar([], [])).codigo, 1);
  const r = await rodar(["--piloto1", "1"], []);
  assert.equal(r.codigo, 1);
  assert.match(r.erros, /Corrida cancelada/);
});

test("argumentos inválidos devolvem código 2", async () => {
  const casos = [
    [["--cor", "azul"], /Argumento desconhecido: --cor/],
    [["--piloto1"], /Falta o valor de --piloto1/],
    [["--piloto1", "Ninguém"], /Piloto desconhecido: Ninguém/],
    [["--rodadas", "0"], /--rodadas deve ser um inteiro entre 1 e 50/],
    [["--rodadas", "2.5"], /--rodadas/],
    [["--semente", "-1"], /--semente/],
    [["--piloto1", "1", "--piloto2", "faísca"], /dois pilotos diferentes/],
  ];
  for (const [argv, mensagem] of casos) {
    const r = await rodar(argv);
    assert.equal(r.codigo, 2, argv.join(" "));
    assert.match(r.erros, mensagem);
  }
});

test("lerArgumentos aplica os padrões", () => {
  assert.deepEqual(lerArgumentos([]), { piloto1: undefined, piloto2: undefined, rodadas: 5, semente: undefined });
});

test("erro inesperado não é engolido", async () => {
  await assert.rejects(
    executar({ argv: { length: 2, 0: "--rodadas", 1: { toString: () => { throw new TypeError("x"); } } } }),
    TypeError,
  );
});
