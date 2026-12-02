/**
 * Acordeão acessível: o botão informa aria-expanded e aria-controls, e o conteúdo
 * fechado recebe `hidden`, então leitores de tela não leem o que está recolhido.
 */
export function setupAccordions(root) {
  const sections = [...root.querySelectorAll('.acordeon')]
  sections.forEach((section, index) => {
    const trigger = section.querySelector('.trigger')
    const content = section.querySelector('.content')
    content.id ||= `acordeon-conteudo-${index + 1}`
    trigger.setAttribute('aria-controls', content.id)

    const setOpen = (open) => {
      section.classList.toggle('open', open)
      trigger.setAttribute('aria-expanded', String(open))
      content.hidden = !open
    }

    setOpen(section.dataset.open === 'true')
    trigger.addEventListener('click', () => setOpen(!section.classList.contains('open')))
  })
  return sections.length
}
