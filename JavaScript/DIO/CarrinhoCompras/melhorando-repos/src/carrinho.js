/**
 * Carrinho imutável: cada operação devolve um carrinho novo e congelado, então um passo inválido
 * nunca deixa o carrinho pela metade. Quantidade de cada item vai de 1 ao estoque do produto.
 */

export const FRETE_CENTAVOS = 1990;
export const FRETE_GRATIS_A_PARTIR_DE = 19900;

export class CarrinhoErro extends Error {}

export function criarCarrinho() {
  return Object.freeze([]);
}

export function adicionar(carrinho, produto, quantidade = 1) {
  exigirQuantidade(quantidade);
  const atual = carrinho.find((item) => item.produto === produto)?.quantidade ?? 0;
  return definir(carrinho, produto, atual + quantidade);
}

export function remover(carrinho, codigo, quantidade = 1) {
  exigirQuantidade(quantidade);
  const item = exigirItem(carrinho, codigo);
  return definir(carrinho, item.produto, Math.max(0, item.quantidade - quantidade));
}

export function alterarQuantidade(carrinho, codigo, quantidade) {
  const item = exigirItem(carrinho, codigo);
  if (!Number.isInteger(quantidade) || quantidade < 0) {
    throw new CarrinhoErro("A quantidade deve ser um inteiro maior ou igual a zero");
  }
  return definir(carrinho, item.produto, quantidade);
}

export function excluir(carrinho, codigo) {
  return definir(carrinho, exigirItem(carrinho, codigo).produto, 0);
}

export function resumo(carrinho) {
  const itens = carrinho.map((item) => ({ ...item, subtotal: item.produto.precoCentavos * item.quantidade }));
  const subtotal = itens.reduce((soma, item) => soma + item.subtotal, 0);
  const frete = subtotal === 0 || subtotal >= FRETE_GRATIS_A_PARTIR_DE ? 0 : FRETE_CENTAVOS;
  return {
    itens,
    unidades: itens.reduce((soma, item) => soma + item.quantidade, 0),
    subtotal,
    frete,
    total: subtotal + frete,
  };
}

function definir(carrinho, produto, quantidade) {
  if (quantidade > produto.estoque) {
    throw new CarrinhoErro(`Estoque insuficiente de ${produto.nome}: há ${produto.estoque} unidade(s)`);
  }
  const outros = carrinho.filter((item) => item.produto !== produto);
  const existe = carrinho.some((item) => item.produto === produto);
  if (quantidade === 0) {
    return Object.freeze(outros);
  }
  const item = Object.freeze({ produto, quantidade });
  return Object.freeze(existe ? carrinho.map((i) => (i.produto === produto ? item : i)) : [...carrinho, item]);
}

function exigirQuantidade(quantidade) {
  if (!Number.isInteger(quantidade) || quantidade < 1) {
    throw new CarrinhoErro("A quantidade deve ser um inteiro positivo");
  }
}

function exigirItem(carrinho, codigo) {
  if (codigo === undefined) {
    throw new CarrinhoErro("Informe o código do produto");
  }
  const item = carrinho.find((i) => i.produto.codigo === String(codigo).trim().toUpperCase());
  if (!item) {
    throw new CarrinhoErro(`${codigo} não está no carrinho`);
  }
  return item;
}
