/** Catálogo fictício com preço em centavos e estoque disponível. */
import { paraCentavos } from "./dinheiro.js";

const produto = (codigo, nome, preco, estoque) =>
  Object.freeze({ codigo, nome, precoCentavos: paraCentavos(preco), estoque });

export const CATALOGO = Object.freeze([
  produto("FONE", "Fone sem fio", "199,90", 5),
  produto("CANECA", "Caneca térmica", "79,00", 10),
  produto("CAMISETA", "Camiseta algodão", "59,90", 8),
  produto("MOCHILA", "Mochila notebook", "149,50", 3),
  produto("CABO", "Cabo USB-C", "24,99", 20),
]);

export function buscarProduto(codigo) {
  return CATALOGO.find((p) => p.codigo === String(codigo).trim().toUpperCase()) ?? null;
}
