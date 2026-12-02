import { calcularVeredito, participantesDe } from './analise.js'

const IMPACTOS = [0.25, 0.5, 1, 2, 3]
const MAXIMO_FALA = 200

/** Padrões de dado pessoal que não podem aparecer em notas nem em perfis. */
export const DADOS_PESSOAIS = Object.freeze([
  ['e-mail', /[\w.+-]+@[\w-]+\.[\w.]+/],
  ['telefone', /\(?\b\d{2}\)?\s?9?\d{4}-?\d{4}\b/],
  ['CPF', /\b\d{3}\.?\d{3}\.?\d{3}-?\d{2}\b/],
  ['perfil de rede social', /(^|\s)@\w{3,}/],
])

export function encontrarDadosPessoais(texto) {
  return DADOS_PESSOAIS.filter(([, padrao]) => padrao.test(texto)).map(([nome]) => nome)
}

function duplicados(lista) {
  const vistos = new Set()
  return lista.filter((id) => (vistos.has(id) ? true : (vistos.add(id), false)))
}

/**
 * Confere a integridade e a rastreabilidade da pesquisa. Devolve a lista de
 * problemas em português; lista vazia significa pesquisa consistente.
 */
export function validarPesquisa(pesquisa) {
  const erros = []
  const participantes = new Set(pesquisa.participantes.map((p) => p.id))
  const grupos = new Set(pesquisa.grupos.map((g) => g.id))
  const notas = new Map(pesquisa.notas.map((n) => [n.id, n]))
  const insights = new Set(pesquisa.insights.map((i) => i.id))
  const oportunidades = new Set(pesquisa.oportunidades.map((o) => o.id))

  for (const [nome, lista] of [
    ['participante', pesquisa.participantes],
    ['nota', pesquisa.notas],
    ['grupo', pesquisa.grupos],
    ['hipótese', pesquisa.hipoteses],
    ['insight', pesquisa.insights],
    ['oportunidade', pesquisa.oportunidades],
  ]) {
    for (const id of duplicados(lista.map((item) => item.id))) erros.push(`${nome} ${id} duplicado`)
  }

  const notasInexistentes = (dono, ids) => {
    for (const id of ids) if (!notas.has(id)) erros.push(`${dono} cita a nota ${id}, que não existe`)
  }

  for (const participante of pesquisa.participantes) {
    for (const dado of encontrarDadosPessoais(participante.perfil)) {
      erros.push(`perfil de ${participante.id} contém ${dado}`)
    }
  }

  for (const nota of pesquisa.notas) {
    if (!participantes.has(nota.participante)) erros.push(`${nota.id}: participante ${nota.participante} não existe`)
    if (!grupos.has(nota.grupo)) erros.push(`${nota.id}: grupo ${nota.grupo} não existe`)
    if (!nota.fala.trim()) erros.push(`${nota.id}: fala vazia`)
    if (nota.fala.length > MAXIMO_FALA) erros.push(`${nota.id}: fala com mais de ${MAXIMO_FALA} caracteres`)
    for (const dado of encontrarDadosPessoais(nota.fala)) erros.push(`${nota.id}: contém ${dado}`)
  }

  for (const grupo of pesquisa.grupos) {
    const ids = pesquisa.notas.filter((n) => n.grupo === grupo.id).map((n) => n.id)
    if (participantesDe(ids, pesquisa).length < 2) {
      erros.push(`grupo "${grupo.titulo}" vem de menos de 2 participantes: é anedota, não padrão`)
    }
  }

  for (const hipotese of pesquisa.hipoteses) {
    notasInexistentes(hipotese.id, [...hipotese.aFavor, ...hipotese.contra])
    const calculado = calcularVeredito(hipotese, pesquisa)
    if (hipotese.veredito !== calculado) {
      erros.push(`${hipotese.id}: declarada "${hipotese.veredito}", mas as evidências indicam "${calculado}"`)
    }
  }

  const insightsUsados = new Set(pesquisa.oportunidades.flatMap((o) => o.insights))
  for (const insight of pesquisa.insights) {
    notasInexistentes(insight.id, insight.notas)
    if (participantesDe(insight.notas, pesquisa).length < 2) {
      erros.push(`${insight.id}: precisa de notas de pelo menos 2 participantes`)
    }
    if (!insightsUsados.has(insight.id)) erros.push(`${insight.id}: não gerou nenhuma oportunidade`)
  }

  for (const oportunidade of pesquisa.oportunidades) {
    for (const id of oportunidade.insights) {
      if (!insights.has(id)) erros.push(`${oportunidade.id} cita o insight ${id}, que não existe`)
    }
    const { alcance, impacto, confianca, esforco } = oportunidade
    if (!(Number.isInteger(alcance) && alcance >= 1 && alcance <= participantes.size)) {
      erros.push(`${oportunidade.id}: alcance deve ser de 1 a ${participantes.size} participantes`)
    }
    if (!IMPACTOS.includes(impacto)) erros.push(`${oportunidade.id}: impacto deve ser ${IMPACTOS.join(', ')}`)
    if (!(confianca > 0 && confianca <= 1)) erros.push(`${oportunidade.id}: confiança deve estar entre 0 e 1`)
    if (!(esforco > 0)) erros.push(`${oportunidade.id}: esforço deve ser positivo`)
  }

  for (const persona of pesquisa.personas) {
    const base = new Set(persona.baseadaEm)
    for (const id of persona.baseadaEm) {
      if (!participantes.has(id)) erros.push(`${persona.nome}: participante ${id} não existe`)
    }
    for (const id of [persona.citacao, ...persona.itens.flatMap((item) => item.notas)]) {
      const nota = notas.get(id)
      if (!nota) erros.push(`${persona.nome} cita a nota ${id}, que não existe`)
      else if (!base.has(nota.participante)) {
        erros.push(`${persona.nome}: ${id} é de ${nota.participante}, fora dos participantes da persona`)
      }
    }
  }

  pesquisa.jornada.etapas.forEach((etapa, indice) => {
    const nome = `etapa ${indice + 1} da jornada`
    if (!(Number.isInteger(etapa.emocao) && etapa.emocao >= -2 && etapa.emocao <= 2)) {
      erros.push(`${nome}: emoção deve ser um inteiro de -2 a 2`)
    }
    notasInexistentes(nome, etapa.dores)
    for (const id of etapa.oportunidades) {
      if (!oportunidades.has(id)) erros.push(`${nome} cita a oportunidade ${id}, que não existe`)
    }
  })

  return erros
}
