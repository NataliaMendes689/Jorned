/**
 * Menu do terminal sem depender de process: cada linha digitada vira um comando que gera um
 * carrinho novo. Erros de uso mostram o motivo e o carrinho continua como estava.
 */
import { CATALOGO, buscarProduto } from "./catalogo.js";
import { CarrinhoErro, adicionar, alterarQuantidade, criarCarrinho, excluir, remover, resumo } from "./carrinho.js";
import { formatar } from "./dinheiro.js";

export const AJUDA = [
  "Comandos:",
  "  catalogo               lista os produtos",
  "  add <código> [qtd]     adiciona ao carrinho",
  "  rm <código> [qtd]      remove unidades",
  "  qtd <código> <n>       muda a quantidade (0 tira o item)",
  "  del <código>           tira o item inteiro",
  "  ver                    mostra o carrinho e o total",
  "  ajuda | sair",
];

function inteiro(texto, padrao) {
  if (texto === undefined) return padrao;
  if (!/^\d+$/.test(texto)) throw new CarrinhoErro(`Quantidade inválida: ${texto}`);
  return Number(texto);
}

function produtoDoCatalogo(codigo) {
  const produto = codigo === undefined ? null : buscarProduto(codigo);
  if (!produto) throw new CarrinhoErro(`Produto não encontrado: ${codigo ?? "(vazio)"}`);
  return produto;
}

export function linhasDoCatalogo() {
  return CATALOGO.map(
    (p) => `  ${p.codigo.padEnd(9)} ${p.nome.padEnd(17)} ${formatar(p.precoCentavos).padStart(10)}  (${p.estoque} em estoque)`,
  );
}

export function linhasDoCarrinho(carrinho) {
  const r = resumo(carrinho);
  if (r.itens.length === 0) return ["Carrinho vazio."];
  return [
    ...r.itens.map(
      (item, i) =>
        `${i + 1}. ${item.produto.nome} — ${formatar(item.produto.precoCentavos)} × ${item.quantidade} = ${formatar(item.subtotal)}`,
    ),
    `Itens: ${r.unidades} unidade(s)`,
    `Subtotal: ${formatar(r.subtotal)}`,
    `Frete: ${r.frete === 0 ? "grátis" : formatar(r.frete)}`,
    `🎁 Total: ${formatar(r.total)}`,
  ];
}

/** Aplica um comando e devolve `{ carrinho, linhas, sair }`. */
export function aplicar(carrinho, linha) {
  const [comando = "", ...args] = linha.trim().split(/\s+/);
  try {
    switch (comando.toLowerCase()) {
      case "":
        return { carrinho, linhas: [] };
      case "catalogo":
        return { carrinho, linhas: linhasDoCatalogo() };
      case "add": {
        const produto = produtoDoCatalogo(args[0]);
        const novo = adicionar(carrinho, produto, inteiro(args[1], 1));
        return { carrinho: novo, linhas: [`✔ ${produto.nome} no carrinho.`] };
      }
      case "rm":
        return { carrinho: remover(carrinho, args[0], inteiro(args[1], 1)), linhas: ["✔ Unidade(s) removida(s)."] };
      case "qtd":
        return { carrinho: alterarQuantidade(carrinho, args[0], inteiro(args[1], undefined)), linhas: ["✔ Quantidade atualizada."] };
      case "del":
        return { carrinho: excluir(carrinho, args[0]), linhas: ["✔ Item excluído."] };
      case "ver":
        return { carrinho, linhas: linhasDoCarrinho(carrinho) };
      case "ajuda":
        return { carrinho, linhas: AJUDA };
      case "sair":
        return { carrinho, linhas: linhasDoCarrinho(carrinho), sair: true };
      default:
        return { carrinho, linhas: [`Comando desconhecido: ${comando}. Digite "ajuda".`] };
    }
  } catch (erro) {
    if (!(erro instanceof CarrinhoErro)) throw erro;
    return { carrinho, linhas: [`✖ ${erro.message}`] };
  }
}

/** `perguntar` devolve a linha digitada ou `null` quando a entrada terminou. */
export async function executar({ perguntar, escrever }) {
  let carrinho = criarCarrinho();
  [ "Bem-vindo(a) ao seu carrinho de compras!", ...AJUDA ].forEach(escrever);
  while (true) {
    const linha = await perguntar("> ");
    const resultado = linha === null ? aplicar(carrinho, "sair") : aplicar(carrinho, linha);
    carrinho = resultado.carrinho;
    resultado.linhas.forEach(escrever);
    if (resultado.sair) return carrinho;
  }
}
