import { calcularVeredito, forcaDosGrupos, indexarNotas, participantesDe, pontoCritico, priorizar } from './analise.js'

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }

export function escapar(texto) {
  return String(texto).replace(/[&<>"']/g, (c) => ESCAPES[c])
}

const numero = (valor) => valor.toLocaleString('pt-BR', { maximumFractionDigits: 2 })
const lista = (itens) => itens.map(escapar).join(', ')

function citacoes(ids, notas) {
  return `<ul class="falas">${ids
    .map((id) => {
      const nota = notas.get(id)
      return `<li><q>${escapar(nota.fala)}</q> <small>${nota.participante} · ${id}</small></li>`
    })
    .join('')}</ul>`
}

function secaoHipoteses(pesquisa, notas) {
  const linhas = pesquisa.hipoteses.map((h) => {
    const veredito = calcularVeredito(h, pesquisa)
    return `<tr><th scope="row">${h.id}</th><td>${escapar(h.texto)}</td>
<td><span class="selo ${veredito}">${veredito}</span></td>
<td>${participantesDe(h.aFavor, pesquisa).length}</td><td>${participantesDe(h.contra, pesquisa).length}</td>
<td><details><summary>${h.aFavor.length + h.contra.length} falas</summary>${citacoes([...h.aFavor, ...h.contra], notas)}</details></td></tr>`
  })
  return `<section aria-labelledby="hipoteses"><h2 id="hipoteses">Hipóteses</h2>
<p>O veredito é calculado: confirmar ou refutar exige pelo menos 3 participantes diferentes do mesmo lado, e esse lado precisa ser maior que o outro.</p>
<table><thead><tr><th scope="col">#</th><th scope="col">Hipótese</th><th scope="col">Veredito</th><th scope="col">A favor</th><th scope="col">Contra</th><th scope="col">Evidências</th></tr></thead>
<tbody>${linhas.join('\n')}</tbody></table></section>`
}

function secaoAfinidade(pesquisa) {
  const total = pesquisa.participantes.length
  const linhas = forcaDosGrupos(pesquisa).map(
    (g) => `<li><span class="titulo">"${escapar(g.titulo)}"</span>
<span class="barra" role="img" aria-label="${g.participantes.length} de ${total} participantes"><span style="width:${(g.participantes.length / total) * 100}%"></span></span>
<span class="meta">${g.participantes.length}/${total} pessoas · ${g.notas.length} notas</span></li>`,
  )
  return `<section aria-labelledby="afinidade"><h2 id="afinidade">Força dos padrões</h2>
<p>Grupos do mapa de afinidade ordenados pelo número de pessoas, não de notas: um padrão é algo que várias pessoas vivem.</p>
<ol class="grupos">${linhas.join('\n')}</ol></section>`
}

function secaoInsights(pesquisa, notas) {
  const itens = pesquisa.insights.map(
    (i) => `<article class="insight"><h3>${i.id}. ${escapar(i.texto)}</h3>
<p class="meta">Participantes: ${lista(participantesDe(i.notas, pesquisa))}</p>${citacoes(i.notas, notas)}</article>`,
  )
  return `<section aria-labelledby="insights"><h2 id="insights">Insights com evidências</h2>${itens.join('\n')}</section>`
}

function secaoOportunidades(pesquisa) {
  const linhas = priorizar(pesquisa).map(
    (o, posicao) => `<tr><td>${posicao + 1}</td><th scope="row">${o.id}</th><td>${escapar(o.texto)}</td><td>${lista(o.insights)}</td>
<td>${o.alcance}</td><td>${numero(o.impacto)}</td><td>${numero(o.confianca * 100)}%</td><td>${numero(o.esforco)}</td><td><strong>${numero(o.rice)}</strong></td></tr>`,
  )
  return `<section aria-labelledby="oportunidades"><h2 id="oportunidades">Oportunidades priorizadas (RICE)</h2>
<table><thead><tr><th scope="col">Ordem</th><th scope="col">#</th><th scope="col">Oportunidade</th><th scope="col">Insights</th><th scope="col">Alcance</th><th scope="col">Impacto</th><th scope="col">Confiança</th><th scope="col">Esforço</th><th scope="col">RICE</th></tr></thead>
<tbody>${linhas.join('\n')}</tbody></table></section>`
}

function secaoJornada(pesquisa) {
  const { jornada } = pesquisa
  const critico = pontoCritico(jornada)
  const etapas = jornada.etapas.map(
    (e, indice) => `<li class="${indice === critico ? 'critico' : ''}"><strong>${indice + 1}. ${escapar(e.nome)}</strong>
<span class="emocao">emoção ${e.emocao > 0 ? '+' : ''}${e.emocao}</span>
<span class="meta">dores: ${e.dores.length ? lista(e.dores) : '—'} · oportunidades: ${lista(e.oportunidades)}</span></li>`,
  )
  return `<section aria-labelledby="jornada"><h2 id="jornada">Jornada de ${escapar(jornada.persona)}</h2>
<p>Ponto crítico: etapa ${critico + 1}, "${escapar(jornada.etapas[critico].nome)}".</p>
<ol class="etapas">${etapas.join('\n')}</ol></section>`
}

function secaoRoteiro(antes, depois) {
  const itens = antes.map(
    (item) => `<li><q>${escapar(item.pergunta)}</q> <small>pergunta ${item.numero}</small>
<ul>${item.problemas.map((p) => `<li><strong>${p.id}</strong>: ${escapar(p.mensagem)}</li>`).join('')}</ul></li>`,
  )
  return `<section aria-labelledby="roteiro"><h2 id="roteiro">Revisão do roteiro</h2>
<p>O linter encontrou ${antes.length} perguntas com viés no roteiro da primeira entrega. No roteiro revisado: ${depois.length}.</p>
<ul class="lint">${itens.join('\n')}</ul></section>`
}

/** Gera o repositório de pesquisa em HTML a partir dos dados. Saída determinística. */
export function gerarRelatorio(pesquisa, { lintAntes, lintDepois }) {
  const notas = indexarNotas(pesquisa)
  const resumo = [
    [pesquisa.participantes.length, 'participantes'],
    [pesquisa.notas.length, 'notas'],
    [pesquisa.grupos.length, 'padrões'],
    [pesquisa.insights.length, 'insights'],
    [pesquisa.oportunidades.length, 'oportunidades'],
  ]
  return `<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Repositório de pesquisa — ${escapar(pesquisa.produto)}</title>
<link rel="stylesheet" href="relatorio.css">
</head>
<body>
<header class="topo">
<h1>Repositório de pesquisa: ${escapar(pesquisa.produto)}</h1>
<p>${escapar(pesquisa.pergunta)}</p>
${pesquisa.simulada ? '<p class="aviso" role="note">Entrevistas simuladas para fins de estudo. Substitua as notas por dados reais antes de decidir algo.</p>' : ''}
<ul class="resumo">${resumo.map(([valor, rotulo]) => `<li><strong>${valor}</strong> ${rotulo}</li>`).join('')}</ul>
</header>
<main>
${secaoHipoteses(pesquisa, notas)}
${secaoAfinidade(pesquisa)}
${secaoInsights(pesquisa, notas)}
${secaoOportunidades(pesquisa)}
${secaoJornada(pesquisa)}
${secaoRoteiro(lintAntes, lintDepois)}
</main>
</body>
</html>
`
}
