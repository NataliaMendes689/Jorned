/** Interactive layer of the prototype: annotations, billing toggle and current-section highlight. */
const notesButton = document.getElementById('toggleNotes')
const notesPanel = document.getElementById('notas')

for (const note of notesPanel.querySelectorAll('li[data-target]')) {
  const target = document.getElementById(note.dataset.target)
  const number = note.id.replace('nota-', '')
  if (target) target.dataset.note = target.dataset.note ? `${target.dataset.note},${number}` : number
}

notesButton.addEventListener('click', () => {
  const show = notesButton.getAttribute('aria-pressed') !== 'true'
  notesButton.setAttribute('aria-pressed', String(show))
  notesButton.textContent = show ? 'Ocultar anotações de UX' : 'Mostrar anotações de UX'
  notesPanel.hidden = !show
  document.body.classList.toggle('show-notes', show)
})

const billing = document.querySelector('[data-billing-toggle]')
billing.addEventListener('click', (event) => {
  const choice = event.target.closest('button[data-billing]')
  if (!choice) return
  for (const button of billing.querySelectorAll('button')) {
    button.setAttribute('aria-pressed', String(button === choice))
  }
  const yearly = choice.dataset.billing === 'anual'
  for (const price of document.querySelectorAll('.wf-price[data-monthly]')) {
    price.textContent = yearly ? price.dataset.yearly : price.dataset.monthly
  }
})

const links = [...document.querySelectorAll('.wf-header nav a')]
if ('IntersectionObserver' in window) {
  const observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries.filter((item) => item.isIntersecting)) {
        for (const link of links) {
          link.setAttribute('aria-current', String(link.hash === `#${entry.target.id}`))
        }
      }
    },
    { rootMargin: '-45% 0px -50% 0px' },
  )
  for (const link of links) {
    const section = document.querySelector(link.hash)
    if (section) observer.observe(section)
  }
}
