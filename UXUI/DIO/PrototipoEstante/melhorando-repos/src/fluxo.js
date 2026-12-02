/**
 * Trata o protótipo como um grafo: cada <section class="screen" id="..."> é uma tela e
 * cada <a href="#id"> dentro dela é uma conexão. Assim dá para provar, sem clicar,
 * que não existe link quebrado, tela órfã ou beco sem saída.
 */
import { parseTags } from './htmlAudit.js'

/** @returns {Map<string, string[]>} tela -> telas de destino, na ordem do HTML. */
export function buildFlow(html) {
  const flow = new Map()
  let current = null
  let depth = 0
  for (const tag of parseTags(html)) {
    if (tag.name === 'section') {
      if (!tag.closing && (tag.attrs.class ?? '').split(/\s+/).includes('screen')) {
        current = tag.attrs.id
        depth = 1
        flow.set(current, [])
        continue
      }
      if (current) depth += tag.closing ? -1 : 1
      if (current && depth === 0) current = null
      continue
    }
    if (current && !tag.closing && tag.name === 'a' && (tag.attrs.href ?? '').startsWith('#')) {
      flow.get(current).push(tag.attrs.href.slice(1))
    }
  }
  return flow
}

/** Telas alcançáveis a partir de `start`, em busca em largura. */
export function reachableFrom(flow, start) {
  const seen = new Set([start])
  const queue = [start]
  while (queue.length > 0) {
    for (const next of flow.get(queue.shift()) ?? []) {
      if (!seen.has(next)) {
        seen.add(next)
        queue.push(next)
      }
    }
  }
  return seen
}

/** Problemas de navegação: links para telas inexistentes, telas inalcançáveis e becos sem saída. */
export function auditFlow(flow, start) {
  const issues = []
  if (!flow.has(start)) return [`a tela inicial "${start}" não existe`]
  for (const [screen, targets] of flow) {
    for (const target of targets) {
      if (!flow.has(target)) issues.push(`"${screen}" leva para "${target}", que não existe`)
    }
    if (!targets.some((t) => t !== screen && flow.has(t))) issues.push(`"${screen}" é um beco sem saída`)
  }
  const reachable = reachableFrom(flow, start)
  for (const screen of flow.keys()) {
    if (!reachable.has(screen)) issues.push(`"${screen}" não é alcançável a partir de "${start}"`)
  }
  return issues
}
