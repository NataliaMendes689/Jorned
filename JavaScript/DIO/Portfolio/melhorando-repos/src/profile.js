/**
 * Regras do JSON do portfólio (schema próprio, versão 2) e funções puras sobre ele.
 * Nada aqui toca no DOM, então tudo é testado direto no Node.
 */

export const SCHEMA_VERSION = 2

const LINK_PROTOCOLS = new Set(['https:', 'http:', 'mailto:'])

/** Devolve a URL se ela for um link absoluto com protocolo permitido; senão, null. */
export function safeHref(url) {
  if (typeof url !== 'string') return null
  try {
    const parsed = new URL(url)
    return LINK_PROTOCOLS.has(parsed.protocol) ? parsed.href : null
  } catch {
    return null
  }
}

/** Imagens podem ser relativas ao site ou https; `javascript:` e `data:` ficam de fora. */
export function safeImageSrc(src) {
  if (typeof src !== 'string' || src.trim() === '') return null
  try {
    const parsed = new URL(src, 'https://site.invalid/')
    return parsed.protocol === 'https:' ? src : null
  } catch {
    return null
  }
}

const isText = (value) => typeof value === 'string' && value.trim() !== ''

/** Lista legível dos problemas do JSON; vazia quando ele está válido. */
export function validateProfile(data) {
  const errors = []
  if (data === null || typeof data !== 'object' || Array.isArray(data)) {
    return ['o perfil precisa ser um objeto JSON']
  }
  if (data.version !== SCHEMA_VERSION) {
    errors.push(`version deve ser ${SCHEMA_VERSION}`)
  }
  for (const field of ['name', 'headline', 'location']) {
    if (!isText(data[field])) errors.push(`${field} é obrigatório`)
  }
  if (data.photo !== undefined && safeImageSrc(data.photo) === null) {
    errors.push('photo precisa ser https ou um caminho relativo')
  }

  const checkList = (name, rules) => {
    if (!Array.isArray(data[name])) {
      errors.push(`${name} deve ser uma lista`)
      return
    }
    data[name].forEach((entry, i) => {
      for (const [field, check, message] of rules) {
        if (!check(entry?.[field])) errors.push(`${name}[${i}].${field} ${message}`)
      }
    })
  }

  checkList('links', [
    ['label', isText, 'é obrigatório'],
    ['url', (u) => safeHref(u) !== null, 'precisa ser https, http ou mailto'],
  ])
  checkList('projects', [
    ['name', isText, 'é obrigatório'],
    ['url', (u) => safeHref(u) !== null, 'precisa ser https ou http'],
    ['tags', (t) => Array.isArray(t) && t.every(isText), 'deve ser uma lista de textos'],
  ])
  checkList('timeline', [
    ['title', isText, 'é obrigatório'],
    ['period', isText, 'é obrigatório'],
  ])
  checkList('languages', [['name', isText, 'é obrigatório']])

  const skills = data.skills
  if (!skills || !Array.isArray(skills.tools) || !Array.isArray(skills.personal)) {
    errors.push('skills.tools e skills.personal devem ser listas')
  } else {
    skills.tools.forEach((tool, i) => {
      if (!isText(tool?.name)) errors.push(`skills.tools[${i}].name é obrigatório`)
      if (safeImageSrc(tool?.logo) === null) errors.push(`skills.tools[${i}].logo inválido`)
    })
    if (!skills.personal.every(isText)) errors.push('skills.personal deve ter só textos')
  }
  return errors
}

/** Tags de todos os projetos, sem repetição e em ordem alfabética (pt-BR). */
export function projectTags(projects) {
  const tags = new Set(projects.flatMap((p) => p.tags))
  return [...tags].sort((a, b) => a.localeCompare(b, 'pt-BR'))
}

/** Projetos com a tag escolhida; `null` mostra todos. */
export function filterProjects(projects, tag) {
  return tag === null ? projects : projects.filter((p) => p.tags.includes(tag))
}
