import { test } from "node:test";
import assert from "node:assert/strict";
import { aplicar, executar, linhasDoCarrinho } from "../src/terminal.js";
import { criarCarrinho } from "../src/carrinho.js";

async function sessao(...entradas) {
  const saida = [];
  const carrinho = await executar({
    perguntar: async () => (entradas.length ? entradas.shift() : null),
    escrever: (linha) => saida.push(linha),
  });
  return { carrinho, texto: saida.join("\n") };
}

test("sessão completa: adiciona, remove, altera, exclui e mostra o total", async () => {
  const { carrinho, texto } = await sessao(
    "catalogo", "add fone", "add caneca 3", "rm caneca", "qtd caneca 2", "add cabo", "del cabo", "", "ver", "sair",
  );
  assert.match(texto, /FONE\s+Fone sem fio\s+R\$ 199,90\s+\(5 em estoque\)/);
  assert.match(texto, /2\. Caneca térmica — R\$ 79,00 × 2 = R\$ 158,00/);
  assert.match(texto, /Frete: grátis/);
  assert.match(texto, /🎁 Total: R\$ 357,90/);
  assert.equal(carrinho.length, 2);
});

test("erros de uso mostram o motivo e não mudam o carrinho", async () => {
  const { carrinho, texto } = await sessao(
    "add", "add relogio", "add fone x", "add fone 9", "rm fone", "qtd", "comprar", "ajuda",
  );
  assert.match(texto, /✖ Produto não encontrado: \(vazio\)/);
  assert.match(texto, /✖ Produto não encontrado: relogio/);
  assert.match(texto, /✖ Quantidade inválida: x/);
  assert.match(texto, /✖ Estoque insuficiente/);
  assert.match(texto, /✖ fone não está no carrinho/);
  assert.match(texto, /✖ Informe o código do produto/);
  assert.match(texto, /Comando desconhecido: comprar/);
  assert.match(texto, /Carrinho vazio\./);
  assert.equal(carrinho.length, 0);
});

test("carrinho barato mostra o frete", () => {
  const { carrinho } = aplicar(criarCarrinho(), "add cabo 2");
  assert.match(linhasDoCarrinho(carrinho).join("\n"), /Frete: R\$ 19,90[\s\S]*Total: R\$ 69,88/);
});

test("erro inesperado não é engolido", () => {
  assert.throws(() => aplicar(null, "add fone"), TypeError);
});
