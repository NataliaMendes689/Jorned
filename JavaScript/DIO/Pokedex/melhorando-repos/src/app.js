import { availableTypes, filterPokemons } from './filter.js'
import { nextPage } from './pagination.js'
import { createPokemonCard, renderDetails } from './render.js'

/**
 * Wires the page. Every dependency (document, API client, observer) is injected,
 * so the whole flow is exercised in tests with jsdom and a fake API.
 */
export const startApp = ({
  doc,
  api,
  pageSize = 12,
  maxRecords = 151,
  IntersectionObserverImpl = globalThis.IntersectionObserver,
}) => {
  const list = doc.getElementById('pokemonList')
  const status = doc.getElementById('status')
  const loadMore = doc.getElementById('loadMore')
  const search = doc.getElementById('search')
  const typeFilter = doc.getElementById('typeFilter')
  const dialog = doc.getElementById('details')
  const detailsBody = doc.getElementById('detailsBody')

  const loaded = []
  let loading = false

  const setStatus = (text, state) => {
    status.textContent = text
    if (state) status.dataset.state = state
    else delete status.dataset.state
  }

  const render = () => {
    const visible = filterPokemons(loaded, { query: search.value, type: typeFilter.value })
    list.replaceChildren(...visible.map((pokemon) => createPokemonCard(doc, pokemon)))
    const filtering = Boolean(search.value || typeFilter.value)
    if (!loading && !status.dataset.state) {
      setStatus(filtering ? `${visible.length} de ${loaded.length} Pokémon carregados` : '')
    }
  }

  const refreshTypes = () => {
    const current = typeFilter.value
    const options = availableTypes(loaded).map((type) => {
      const option = doc.createElement('option')
      option.value = type
      option.textContent = type
      return option
    })
    const all = doc.createElement('option')
    all.value = ''
    all.textContent = 'Todos'
    typeFilter.replaceChildren(all, ...options)
    typeFilter.value = current
  }

  const loadNext = async () => {
    const page = nextPage(loaded.length, pageSize, maxRecords)
    if (!page || loading) return
    loading = true
    loadMore.disabled = true
    setStatus('Carregando Pokémon...')
    try {
      const pokemons = await api.getPage(page)
      loaded.push(...pokemons)
      setStatus('')
      refreshTypes()
    } catch (error) {
      setStatus(`Não foi possível carregar: ${error.message} Tente novamente.`, 'error')
    } finally {
      loading = false
      loadMore.disabled = false
      const done = nextPage(loaded.length, pageSize, maxRecords) === null
      loadMore.hidden = done
      if (done) observer?.disconnect()
      render()
    }
  }

  const openDetails = (number) => {
    const pokemon = loaded.find((item) => item.number === number)
    if (!pokemon) return
    renderDetails(doc, detailsBody, pokemon)
    dialog.showModal()
  }

  loadMore.addEventListener('click', () => {
    delete status.dataset.state
    loadNext()
  })
  search.addEventListener('input', render)
  typeFilter.addEventListener('change', render)
  list.addEventListener('click', (event) => {
    const card = event.target.closest('button[data-number]')
    if (card) openDetails(Number(card.dataset.number))
  })
  dialog.addEventListener('click', (event) => {
    if (event.target === dialog || event.target.closest('[data-close]')) dialog.close()
  })

  const observer = IntersectionObserverImpl
    ? new IntersectionObserverImpl((entries) => {
        if (entries.some((entry) => entry.isIntersecting) && !search.value && !typeFilter.value && !status.dataset.state) {
          loadNext()
        }
      })
    : null
  observer?.observe(doc.getElementById('sentinel'))

  const firstLoad = loadNext()
  return { loadNext, firstLoad, get loaded() { return [...loaded] } }
}
