import { test } from "node:test";
import assert from "node:assert/strict";
import { PILOTOS, buscarPiloto } from "../src/pilotos.js";
import { ATAQUES, criarSorteio } from "../src/sorteio.js";
import { correr } from "../src/corrida.js";
import { narrar } from "../src/narrador.js";

const [faisca, brisa, , brasa, garoa] = PILOTOS;

/** Sorteio roteirizado: cada chamada consome o próximo valor da sua fila. */
function roteiro({ blocos = [], dados = [], ataques = [], turbos = [] }) {
  return {
    bloco: () => blocos.shift(),
    dado: () => dados.shift(),
    ataque: () => ataques.shift(),
    turbo: () => turbos.shift(),
  };
}

test("busca piloto por número ou nome sem acento e maiúscula", () => {
  assert.equal(buscarPiloto("1"), faisca);
  assert.equal(buscarPiloto("  FAISCA "), faisca);
  assert.equal(buscarPiloto("garoa"), garoa);
  assert.equal(buscarPiloto("7"), null);
  assert.equal(buscarPiloto("0"), null);
  assert.equal(buscarPiloto("Relâmpago"), null);
  assert.ok(Object.isFrozen(PILOTOS) && Object.isFrozen(faisca));
});

test("mesma semente reproduz a mesma corrida", () => {
  const a = correr(faisca, garoa, { sorteio: criarSorteio(42) });
  const b = correr(faisca, garoa, { sorteio: criarSorteio(42) });
  assert.deepEqual(a, b);
  assert.equal(a.rodadas.length, 5);
});

test("sorteio produz só valores válidos", () => {
  const sorteio = criarSorteio(1);
  const vistos = { blocos: new Set(), dados: new Set(), ataques: new Set(), turbos: new Set() };
  for (let i = 0; i < 2000; i++) {
    vistos.blocos.add(sorteio.bloco());
    vistos.dados.add(sorteio.dado());
    vistos.ataques.add(sorteio.ataque());
    vistos.turbos.add(sorteio.turbo());
  }
  assert.deepEqual([...vistos.blocos].sort(), ["CONFRONTO", "CURVA", "RETA"]);
  assert.deepEqual([...vistos.dados].sort(), [1, 2, 3, 4, 5, 6]);
  assert.deepEqual(vistos.ataques, new Set([ATAQUES.oleo, ATAQUES.bomba]));
  assert.equal(vistos.turbos.size, 2);
  const semSemente = criarSorteio().dado();
  assert.ok(semSemente >= 1 && semSemente <= 6);
});

test("reta usa velocidade e curva usa manobrabilidade; empate não pontua", () => {
  const r = correr(brasa, brisa, {
    rodadas: 3,
    sorteio: roteiro({ blocos: ["RETA", "CURVA", "RETA"], dados: [1, 1, 1, 6, 1, 3] }),
  });
  assert.deepEqual(r.rodadas.map((x) => x.lider), [0, 1, null]);
  assert.equal(r.rodadas[0].rolagens[0].total, 6);
  assert.equal(r.rodadas[1].rolagens[1].total, 10);
  assert.deepEqual(r.placar, [1, 1]);
  assert.equal(r.vencedor, null);
});

test("confronto tira pontos sem deixar negativo e pode dar turbo", () => {
  const r = correr(faisca, garoa, {
    rodadas: 4,
    sorteio: roteiro({
      blocos: ["RETA", "RETA", "CONFRONTO", "CONFRONTO"],
      dados: [6, 1, 6, 1, 1, 6, 6, 5],
      ataques: [ATAQUES.bomba],
      turbos: [true],
    }),
  });
  const confronto = r.rodadas[2];
  assert.equal(confronto.lider, 1);
  assert.equal(confronto.pontosPerdidos, 2);
  assert.deepEqual(confronto.placar, [0, 1]);
  assert.equal(r.rodadas[3].lider, null);
  assert.equal(r.vencedor, garoa);
});

test("perdedor sem pontos não fica negativo", () => {
  const r = correr(brasa, brisa, {
    rodadas: 1,
    sorteio: roteiro({ blocos: ["CONFRONTO"], dados: [6, 1], ataques: [ATAQUES.oleo], turbos: [false] }),
  });
  assert.equal(r.rodadas[0].pontosPerdidos, 0);
  assert.deepEqual(r.placar, [0, 0]);
});

test("mesmo piloto dos dois lados é recusado", () => {
  assert.throws(() => correr(faisca, faisca, { sorteio: criarSorteio(1) }), RangeError);
});

test("narrador descreve cada desfecho", () => {
  const r = correr(faisca, garoa, {
    rodadas: 5,
    sorteio: roteiro({
      blocos: ["RETA", "CURVA", "CONFRONTO", "CONFRONTO", "CONFRONTO"],
      dados: [6, 1, 3, 2, 1, 6, 6, 1, 3, 2],
      ataques: [ATAQUES.oleo, ATAQUES.bomba],
      turbos: [false, true],
    }),
  });
  const texto = narrar(r).join("\n");
  assert.match(texto, /Faísca marcou um ponto!/);
  assert.match(texto, /Empate no bloco: ninguém pontua\./);
  assert.match(texto, /Garoa acertou uma mancha de óleo: Faísca perdeu 1 ponto\(s\)\./);
  assert.match(texto, /Faísca acertou uma bomba: Garoa não tinha pontos a perder\. Faísca ganhou um turbo/);
  assert.match(texto, /Confronto empatado: ninguém perde pontos\./);
  assert.match(texto, /🏆 Faísca venceu a corrida!/);
  assert.match(narrar(correr(brasa, brisa, { rodadas: 1, sorteio: roteiro({ blocos: ["RETA"], dados: [1, 3] }) })).join("\n"), /empatada/);
});
