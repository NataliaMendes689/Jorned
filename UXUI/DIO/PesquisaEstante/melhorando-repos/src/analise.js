/**
 * Análises que antes eram feitas à mão: veredito das hipóteses, força de cada
 * grupo do mapa de afinidade, priorização RICE e ponto crítico da jornada.
 */

/** Mínimo de participantes distintos para sustentar um veredito. */
export const MINIMO_PARA_VEREDITO = 3

export function indexarNotas(pesquisa) {
  return new Map(pesquisa.notas.map((nota) => [nota.id, nota]))
}

/** Participantes distintos por trás de uma lista de notas, em ordem. */
export function participantesDe(idsNotas, pesquisa) {
  const notas = indexarNotas(pesquisa)
  const ids = idsNotas.map((id) => notas.get(id)?.participante).filter(Boolean)
  return [...new Set(ids)].sort()
}

/**
 * Uma hipótese só é confirmada (ou refutada) quando pelo menos três pessoas
 * diferentes a sustentam (ou a contradizem) e esse lado é maior que o outro.
 * Contar pessoas, e não notas, impede que um participante falante decida sozinho.
 */
export function calcularVeredito(hipotese, pesquisa) {
  const aFavor = participantesDe(hipotese.aFavor, pesquisa).length
  const contra = participantesDe(hipotese.contra, pesquisa).length
  if (aFavor >= MINIMO_PARA_VEREDITO && aFavor > contra) return 'confirmada'
  if (contra >= MINIMO_PARA_VEREDITO && contra > aFavor) return 'refutada'
  return 'inconclusiva'
}

/** Grupos do mapa de afinidade ordenados pela quantidade de pessoas que os sustentam. */
export function forcaDosGrupos(pesquisa) {
  return pesquisa.grupos
    .map((grupo) => {
      const notas = pesquisa.notas.filter((nota) => nota.grupo === grupo.id).map((nota) => nota.id)
      return { ...grupo, notas, participantes: participantesDe(notas, pesquisa) }
    })
    .sort((a, b) => b.participantes.length - a.participantes.length || b.notas.length - a.notas.length)
}

/** RICE = alcance × impacto × confiança ÷ esforço. */
export function rice({ alcance, impacto, confianca, esforco }) {
  return Math.round(((alcance * impacto * confianca) / esforco) * 100) / 100
}

export function priorizar(pesquisa) {
  return pesquisa.oportunidades
    .map((oportunidade) => ({ ...oportunidade, rice: rice(oportunidade) }))
    .sort((a, b) => b.rice - a.rice)
}

/** Índice da etapa de menor emoção; em empate, a primeira. */
export function pontoCritico(jornada) {
  return jornada.etapas.reduce(
    (menor, etapa, indice) => (etapa.emocao < jornada.etapas[menor].emocao ? indice : menor),
    0,
  )
}
