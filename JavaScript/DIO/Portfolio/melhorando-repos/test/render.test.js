import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { setupAccordions } from '../src/accordion.js'
import { renderProfile } from '../src/render.js'
import { pageDocument, readProfile } from './helpers.js'

const texts = (doc, selector) => [...doc.querySelectorAll(selector)].map((n) => n.textContent)

describe('renderProfile com o index.html real', () => {
  it('preenche cabeçalho, skills, idiomas, projetos e trajetória', () => {
    const doc = pageDocument()
    const profile = readProfile()
    renderProfile(doc, profile)

    assert.equal(doc.getElementById('profile-name').textContent, 'Natalia Mendes')
    assert.equal(doc.getElementById('profile-photo').alt, 'Foto de Natalia Mendes')
    assert.equal(doc.title, 'Portfólio de Natalia Mendes')
    assert.equal(doc.querySelectorAll('#skills-tools img').length, profile.skills.tools.length)
    assert.deepEqual(texts(doc, '#languages li'), ['Português (nativo)'])
    assert.equal(doc.querySelectorAll('#projects > li').length, profile.projects.length)
    assert.equal(doc.getElementById('projects-count').textContent, `${profile.projects.length} projetos`)
    assert.equal(doc.querySelectorAll('#timeline li').length, profile.timeline.length)
  })

  it('abre links externos com rel="noopener noreferrer"', () => {
    const doc = pageDocument()
    renderProfile(doc, readProfile())
    for (const a of doc.querySelectorAll('#projects a, #profile-links a')) {
      assert.equal(a.target, '_blank')
      assert.equal(a.rel, 'noopener noreferrer')
    }
  })

  it('trata HTML do JSON como texto e não cria link para URL perigosa', () => {
    const doc = pageDocument()
    const profile = readProfile()
    profile.name = '<img src=x onerror=alert(1)>'
    profile.links = [
      { label: 'e-mail', url: 'mailto:dev@example.com' },
      { label: 'ruim', url: 'javascript:alert(1)' },
    ]
    profile.languages = [{ name: 'Inglês' }]
    profile.projects = [{ name: '<script>x</script>', url: 'javascript:alert(1)', tags: ['T'] }]
    profile.timeline = [{ title: 'T', period: 'P' }]
    renderProfile(doc, profile)

    assert.equal(doc.getElementById('profile-name').textContent, '<img src=x onerror=alert(1)>')
    assert.equal(doc.querySelectorAll('img[onerror], script:not([type])').length, 0)
    const [mail, bad] = doc.querySelectorAll('#profile-links li > *')
    assert.equal(mail.getAttribute('href'), 'mailto:dev@example.com')
    assert.equal(mail.hasAttribute('target'), false)
    assert.equal(bad.tagName, 'SPAN')
    assert.equal(doc.querySelector('#projects .project-link').tagName, 'SPAN')
    assert.deepEqual(texts(doc, '#languages li'), ['Inglês'])
    assert.equal(doc.getElementById('projects-count').textContent, '1 projeto')
  })

  it('mantém a foto padrão quando a do JSON é insegura', () => {
    const doc = pageDocument()
    const before = doc.getElementById('profile-photo').src
    renderProfile(doc, { ...readProfile(), photo: 'javascript:alert(1)' })
    assert.equal(doc.getElementById('profile-photo').src, before)
  })
})

describe('filtro por tag', () => {
  it('filtra a lista e marca o chip ativo com aria-pressed', () => {
    const doc = pageDocument()
    renderProfile(doc, readProfile())
    const chip = (label) => [...doc.querySelectorAll('#project-filters button')].find((b) => b.textContent === label)

    assert.equal(chip('Todos').getAttribute('aria-pressed'), 'true')
    chip('Docker').click()
    assert.deepEqual(texts(doc, '#projects > li > h3'), ['Jorned', 'Cluster Swarm'])
    assert.equal(chip('Docker').getAttribute('aria-pressed'), 'true')
    assert.equal(chip('Todos').getAttribute('aria-pressed'), 'false')

    chip('Todos').click()
    assert.equal(doc.querySelectorAll('#projects > li').length, readProfile().projects.length)
  })
})

describe('acordeão acessível', () => {
  it('liga aria-controls, respeita data-open e alterna hidden e aria-expanded', () => {
    const doc = pageDocument()
    assert.equal(setupAccordions(doc), 4)
    const [skills, idiomas] = doc.querySelectorAll('.acordeon')
    const trigger = idiomas.querySelector('.trigger')
    const content = idiomas.querySelector('.content')

    assert.equal(skills.querySelector('.trigger').getAttribute('aria-expanded'), 'true')
    assert.equal(trigger.getAttribute('aria-controls'), content.id)
    assert.equal(trigger.getAttribute('aria-expanded'), 'false')
    assert.equal(content.hidden, true)

    trigger.click()
    assert.equal(trigger.getAttribute('aria-expanded'), 'true')
    assert.equal(content.hidden, false)
    assert.ok(idiomas.classList.contains('open'))

    trigger.click()
    assert.equal(content.hidden, true)
  })

  it('preserva um id que o conteúdo já tenha', () => {
    const doc = pageDocument()
    doc.querySelector('.acordeon .content').id = 'meu-id'
    setupAccordions(doc)
    assert.equal(doc.querySelector('.acordeon .trigger').getAttribute('aria-controls'), 'meu-id')
  })
})
