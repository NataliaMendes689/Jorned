/**
 * Orçamento de projeto em centavos: horas × valor/hora, reserva de contingência,
 * imposto embutido no preço (gross-up) e parcelas que fecham no centavo.
 */

export function calcularOrcamento({ etapas, valorHora, contingencia = 0, aliquota = 0, parcelas = [100] }) {
  if (parcelas.reduce((a, b) => a + b, 0) !== 100) throw new Error('as parcelas precisam somar 100%')
  if (aliquota < 0 || aliquota >= 1) throw new Error('alíquota deve estar entre 0 e 1')
  const horas = etapas.reduce((soma, etapa) => soma + etapa.horas, 0)
  const servico = horas * valorHora
  const reserva = Math.round(servico * contingencia)
  // Imposto incide sobre o preço final: preço = líquido / (1 − alíquota).
  const total = Math.round((servico + reserva) / (1 - aliquota))
  return {
    horas,
    servico,
    reserva,
    imposto: total - servico - reserva,
    total,
    parcelas: dividirEmParcelas(total, parcelas),
  }
}

/**
 * Divide um valor em percentuais sem perder centavos: arredonda para baixo e
 * entrega as sobras às parcelas com maior parte fracionária (maiores restos).
 */
export function dividirEmParcelas(total, percentuais) {
  const exatos = percentuais.map((p) => (total * p) / 100)
  const base = exatos.map(Math.floor)
  let sobra = total - base.reduce((a, b) => a + b, 0)
  const ordem = exatos
    .map((valor, indice) => ({ indice, resto: valor - Math.floor(valor) }))
    .sort((a, b) => b.resto - a.resto || a.indice - b.indice)
  for (const { indice } of ordem) {
    if (sobra === 0) break
    base[indice] += 1
    sobra -= 1
  }
  return base
}
