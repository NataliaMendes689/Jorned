import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { beforeEach, describe, it } from 'node:test'
import { JSDOM } from 'jsdom'
import { startApp } from '../src/app.js'
import { createPokeApi } from '../src/pokeApi.js'
import { createPokemonCard } from '../src/render.js'
import { createFakeFetch } from './fixtures.js'

const html = readFileSync(new URL('../index.html', import.meta.url), 'utf8')

const setup = (options = {}) => {
  const dom = new JSDOM(html)
  const doc = dom.window.document
  const dialog = doc.getElementById('details')
  dialog.showModal = function () { this.setAttribute('open', '') }
  dialog.close = function () { this.removeAttribute('open') }
  const { fetchFn, calls } = createFakeFetch(options)
  const api = createPokeApi({ fetchFn, baseUrl: 'https://api.example' })
  const app = startApp({ doc, api, pageSize: 4, maxRecords: options.maxRecords ?? 9, IntersectionObserverImpl: null })
  return { dom, doc, app, calls }
}

const cards = (doc) => [...doc.querySelectorAll('#pokemonList .pokemon')]
const type = (doc, id, value, event = 'input') => {
  const field = doc.getElementById(id)
  field.value = value
  field.dispatchEvent(new field.ownerDocument.defaultView.Event(event))
}

describe('startApp', () => {
  let ctx
  beforeEach(async () => {
    ctx = setup()
    await ctx.app.firstLoad
  })

  it('renderiza a primeira página como botões acessíveis', () => {
    assert.equal(cards(ctx.doc).length, 4)
    const first = cards(ctx.doc)[0]
    assert.equal(first.getAttribute('aria-label'), 'Ver detalhes de bulbasaur')
    assert.equal(first.querySelector('.number').textContent, '#001')
    assert.ok(first.classList.contains('grass'))
  })

  it('carrega mais páginas e esconde o botão ao chegar no limite', async () => {
    const button = ctx.doc.getElementById('loadMore')
    button.click()
    await new Promise((resolve) => setTimeout(resolve, 0))
    await ctx.app.loadNext()
    assert.equal(cards(ctx.doc).length, 9)
    assert.equal(button.hidden, true)
  })

  it('filtra pela busca e informa quantos aparecem', () => {
    type(ctx.doc, 'search', 'saur')
    assert.deepEqual(
      cards(ctx.doc).map((card) => card.querySelector('.name').textContent),
      ['bulbasaur', 'ivysaur', 'venusaur'],
    )
    assert.equal(ctx.doc.getElementById('status').textContent, '3 de 4 Pokémon carregados')
  })

  it('oferece no seletor apenas os tipos já carregados e filtra por ele', () => {
    const options = [...ctx.doc.querySelectorAll('#typeFilter option')].map((option) => option.value)
    assert.deepEqual(options, ['', 'fire', 'grass', 'poison'])
    type(ctx.doc, 'typeFilter', 'fire', 'change')
    assert.deepEqual(cards(ctx.doc).map((card) => card.querySelector('.name').textContent), ['charmander'])
  })

  it('abre os detalhes com atributos e fecha pelo botão', () => {
    cards(ctx.doc)[3].click()
    const dialog = ctx.doc.getElementById('details')
    assert.ok(dialog.hasAttribute('open'))
    assert.equal(ctx.doc.getElementById('detailsTitle').textContent, 'charmander')
    assert.match(dialog.textContent, /Altura70 cm/)
    assert.match(dialog.textContent, /Ataque49/)

    dialog.querySelector('[data-close]').click()
    assert.equal(dialog.hasAttribute('open'), false)
  })
})

describe('startApp com falha na API', () => {
  it('mostra o erro e permite tentar de novo', async () => {
    const ctx = setup({ failOnce: true })
    await ctx.app.firstLoad
    const status = ctx.doc.getElementById('status')
    assert.equal(status.dataset.state, 'error')
    assert.match(status.textContent, /HTTP 503/)

    ctx.doc.getElementById('loadMore').click()
    await new Promise((resolve) => setTimeout(resolve, 10))
    assert.equal(cards(ctx.doc).length, 4)
    assert.equal(status.dataset.state, undefined)
  })
})

describe('createPokemonCard', () => {
  it('nunca interpreta HTML vindo da API', () => {
    const doc = new JSDOM('').window.document
    const card = createPokemonCard(doc, {
      number: 1,
      name: '<img src=x onerror=alert(1)>',
      type: 'normal',
      types: ['normal'],
      photo: 'x.png',
    })
    assert.equal(card.querySelector('.name').textContent, '<img src=x onerror=alert(1)>')
    assert.equal(card.querySelectorAll('img').length, 1)
  })
})
