import { test } from "node:test";
import assert from "node:assert/strict";
import { formatar, paraCentavos } from "../src/dinheiro.js";
import { CATALOGO, buscarProduto } from "../src/catalogo.js";
import {
  CarrinhoErro, FRETE_CENTAVOS, adicionar, alterarQuantidade, criarCarrinho, excluir, remover, resumo,
} from "../src/carrinho.js";

const fone = buscarProduto("fone");
const caneca = buscarProduto(" CANECA ");
const cabo = buscarProduto("cabo");

test("dinheiro em centavos aceita ponto ou vírgula e formata em reais", () => {
  assert.equal(paraCentavos("199,90"), 19990);
  assert.equal(paraCentavos("24.9"), 2490);
  assert.equal(paraCentavos("7"), 700);
  for (const invalido of ["-1", "1,999", "abc", "", "1.000,00"]) {
    assert.throws(() => paraCentavos(invalido), RangeError);
  }
  assert.equal(formatar(123456), "R$ 1.234,56");
});

test("catálogo é congelado e a busca ignora caixa e espaços", () => {
  assert.ok(Object.isFrozen(CATALOGO) && Object.isFrozen(fone));
  assert.equal(fone.precoCentavos, 19990);
  assert.equal(buscarProduto("nada"), null);
});

test("adicionar soma quantidades do mesmo produto sem mutar o carrinho anterior", () => {
  const vazio = criarCarrinho();
  const um = adicionar(vazio, caneca);
  const tres = adicionar(um, caneca, 2);
  assert.equal(vazio.length, 0);
  assert.equal(um[0].quantidade, 1);
  assert.equal(tres[0].quantidade, 3);
  assert.ok(Object.isFrozen(tres) && Object.isFrozen(tres[0]));
});

test("subtotal acompanha a quantidade atual (bug do subtotal fixo da versão de referência)", () => {
  const c = remover(adicionar(criarCarrinho(), caneca, 3), "caneca");
  assert.equal(resumo(c).subtotal, 2 * 7900);
});

test("remover tira unidades e o item some ao chegar a zero", () => {
  const c = adicionar(adicionar(criarCarrinho(), fone), caneca, 2);
  assert.deepEqual(remover(c, "caneca", 5).map((i) => i.produto), [fone]);
  assert.throws(() => remover(c, "cabo"), CarrinhoErro);
  assert.throws(() => remover(c, "caneca", 0), CarrinhoErro);
});

test("alterar quantidade respeita estoque e zero exclui; a ordem dos itens é mantida", () => {
  const c = adicionar(adicionar(criarCarrinho(), fone), caneca);
  const alterado = alterarQuantidade(c, "fone", 4);
  assert.deepEqual(alterado.map((i) => [i.produto.codigo, i.quantidade]), [["FONE", 4], ["CANECA", 1]]);
  assert.equal(alterarQuantidade(c, "fone", 0).length, 1);
  assert.throws(() => alterarQuantidade(c, "fone", 6), /Estoque insuficiente de Fone sem fio: há 5/);
  assert.throws(() => alterarQuantidade(c, "fone", -1), CarrinhoErro);
  assert.throws(() => alterarQuantidade(c, "fone", 1.5), CarrinhoErro);
  assert.throws(() => adicionar(c, fone, 5), CarrinhoErro);
});

test("excluir tira o item inteiro", () => {
  const c = adicionar(criarCarrinho(), cabo, 3);
  assert.equal(excluir(c, "cabo").length, 0);
  assert.throws(() => excluir(c, "fone"), /fone não está no carrinho/);
});

test("frete cobrado abaixo de R$ 199,00 e grátis a partir dele; carrinho vazio não paga frete", () => {
  assert.deepEqual(resumo(criarCarrinho()), { itens: [], unidades: 0, subtotal: 0, frete: 0, total: 0 });
  const barato = resumo(adicionar(criarCarrinho(), cabo, 2));
  assert.equal(barato.frete, FRETE_CENTAVOS);
  assert.equal(barato.total, 2 * 2499 + FRETE_CENTAVOS);
  const caro = resumo(adicionar(adicionar(criarCarrinho(), fone), cabo));
  assert.equal(caro.frete, 0);
  assert.equal(caro.unidades, 2);
  assert.equal(caro.total, 19990 + 2499);
});
