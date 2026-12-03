/** Dinheiro sempre em centavos inteiros; texto só na entrada e na saída. */

const FORMATO = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });

export function formatar(centavos) {
  return FORMATO.format(centavos / 100).replace(/ /g, " ");
}

/** Aceita "199,90", "199.90" ou "199"; recusa sinais, letras e mais de duas casas. */
export function paraCentavos(texto) {
  const limpo = String(texto).trim();
  const partes = /^(\d+)(?:[.,](\d{1,2}))?$/.exec(limpo);
  if (!partes) {
    throw new RangeError(`Valor inválido: ${texto}`);
  }
  return Number(partes[1]) * 100 + Number((partes[2] ?? "0").padEnd(2, "0"));
}
