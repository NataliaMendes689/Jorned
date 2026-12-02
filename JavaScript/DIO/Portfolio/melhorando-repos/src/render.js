/**
 * Renderização sem innerHTML: todo texto vindo do JSON entra por textContent e todo
 * link passa por safeHref. Um nome de projeto como `<img onerror=...>` aparece como
 * texto e nunca vira código.
 */
import { filterProjects, projectTags, safeHref, safeImageSrc } from './profile.js'

export function el(doc, tag, props = {}, children = []) {
  const node = doc.createElement(tag)
  for (const [key, value] of Object.entries(props)) {
    if (value === null || value === undefined) continue
    if (key === 'text') node.textContent = value
    else if (key === 'className') node.className = value
    else node.setAttribute(key, value)
  }
  for (const child of children) node.append(child)
  return node
}

function externalLink(doc, href, text, className) {
  const safe = safeHref(href)
  if (safe === null) return el(doc, 'span', { text, className })
  const external = !safe.startsWith('mailto:')
  return el(doc, 'a', {
    href: safe,
    text,
    className,
    target: external ? '_blank' : null,
    rel: external ? 'noopener noreferrer' : null,
  })
}

export function renderHeader(doc, profile) {
  const photo = doc.getElementById('profile-photo')
  const src = safeImageSrc(profile.photo)
  if (src) photo.src = src
  photo.alt = `Foto de ${profile.name}`
  doc.getElementById('profile-name').textContent = profile.name
  doc.getElementById('profile-headline').textContent = profile.headline
  doc.getElementById('profile-location').textContent = profile.location
  doc.getElementById('profile-links').replaceChildren(
    ...profile.links.map((link) =>
      el(doc, 'li', { className: `link ${link.icon ?? ''}`.trim() }, [
        externalLink(doc, link.url, link.label),
      ]),
    ),
  )
  doc.title = `Portfólio de ${profile.name}`
}

export function renderSkills(doc, skills) {
  doc.getElementById('skills-tools').replaceChildren(
    ...skills.tools.map((tool) =>
      el(doc, 'li', {}, [
        el(doc, 'img', { src: safeImageSrc(tool.logo), alt: tool.name, title: tool.name }),
      ]),
    ),
  )
  doc.getElementById('skills-personal').replaceChildren(
    ...skills.personal.map((skill) => el(doc, 'li', { text: skill })),
  )
}

export function renderLanguages(doc, languages) {
  doc.getElementById('languages').replaceChildren(
    ...languages.map((lang) =>
      el(doc, 'li', { text: lang.level ? `${lang.name} (${lang.level})` : lang.name }),
    ),
  )
}

export function renderProjectList(doc, projects) {
  const list = doc.getElementById('projects')
  list.replaceChildren(
    ...projects.map((project) =>
      el(doc, 'li', {}, [
        el(doc, 'h3', { text: project.name, className: project.github ? 'github' : null }),
        project.description ? el(doc, 'p', { text: project.description }) : '',
        el(
          doc,
          'ul',
          { className: 'tags', 'aria-label': 'Tecnologias' },
          project.tags.map((tag) => el(doc, 'li', { text: tag })),
        ),
        externalLink(doc, project.url, 'Ver no GitHub', 'project-link'),
      ]),
    ),
  )
  doc.getElementById('projects-count').textContent =
    projects.length === 1 ? '1 projeto' : `${projects.length} projetos`
}

/** Chips de filtro por tag. Usa aria-pressed para leitores de tela saberem qual está ativo. */
export function renderProjects(doc, projects) {
  const filters = doc.getElementById('project-filters')
  let active = null

  const update = () => {
    for (const button of filters.querySelectorAll('button')) {
      const tag = button.dataset.tag || null
      button.setAttribute('aria-pressed', String(tag === active))
    }
    renderProjectList(doc, filterProjects(projects, active))
  }

  const chip = (tag, label) => {
    const button = el(doc, 'button', { type: 'button', 'data-tag': tag ?? '', text: label })
    button.addEventListener('click', () => {
      active = tag
      update()
    })
    return button
  }

  filters.replaceChildren(chip(null, 'Todos'), ...projectTags(projects).map((t) => chip(t, t)))
  update()
}

export function renderTimeline(doc, timeline) {
  doc.getElementById('timeline').replaceChildren(
    ...timeline.map((item) =>
      el(doc, 'li', {}, [
        el(doc, 'h3', { className: 'title', text: item.title }),
        el(doc, 'p', { className: 'period', text: item.period }),
        item.description ? el(doc, 'p', { text: item.description }) : '',
      ]),
    ),
  )
}

export function renderProfile(doc, profile) {
  renderHeader(doc, profile)
  renderSkills(doc, profile.skills)
  renderLanguages(doc, profile.languages)
  renderProjects(doc, profile.projects)
  renderTimeline(doc, profile.timeline)
}
