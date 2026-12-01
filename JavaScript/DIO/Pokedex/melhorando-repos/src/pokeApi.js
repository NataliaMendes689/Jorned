import { toPokemon } from './pokemon.js'

export class PokeApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'PokeApiError'
    this.status = status
  }
}

/**
 * PokéAPI client. fetch is injected so tests run offline, and details are cached by URL
 * so scrolling back or opening a card twice never repeats a request.
 */
export const createPokeApi = ({ fetchFn = globalThis.fetch, baseUrl = 'https://pokeapi.co/api/v2' } = {}) => {
  const cache = new Map()

  const getJson = async (url, signal) => {
    const response = await fetchFn(url, { signal })
    if (!response.ok) {
      throw new PokeApiError(`A PokéAPI respondeu com HTTP ${response.status}.`, response.status)
    }
    return response.json()
  }

  const getDetail = (url, signal) => {
    if (!cache.has(url)) {
      const request = getJson(url, signal).then(toPokemon)
      cache.set(url, request)
      request.catch(() => cache.delete(url))
    }
    return cache.get(url)
  }

  return {
    async getPage({ offset, limit }, signal) {
      const list = await getJson(`${baseUrl}/pokemon?offset=${offset}&limit=${limit}`, signal)
      return Promise.all(list.results.map((entry) => getDetail(entry.url, signal)))
    },
    getDetail,
    get cacheSize() {
      return cache.size
    },
  }
}
