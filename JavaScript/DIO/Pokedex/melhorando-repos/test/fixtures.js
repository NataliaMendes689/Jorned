/** Builds a PokéAPI-shaped detail payload for offline tests. */
export const detailPayload = (id, name, types, overrides = {}) => ({
  id,
  name,
  height: 7,
  weight: 69,
  types: types.map((type, index) => ({ slot: index + 1, type: { name: type } })),
  abilities: [{ ability: { name: 'overgrow' } }],
  stats: [
    { base_stat: 45, stat: { name: 'hp' } },
    { base_stat: 49, stat: { name: 'attack' } },
  ],
  sprites: { other: { dream_world: { front_default: `https://img.example/${id}.svg` } } },
  ...overrides,
})

const NAMES = ['bulbasaur', 'ivysaur', 'venusaur', 'charmander', 'charmeleon', 'charizard', 'squirtle', 'wartortle', 'blastoise']
const TYPES = [['grass', 'poison'], ['grass', 'poison'], ['grass', 'poison'], ['fire'], ['fire'], ['fire', 'flying'], ['water'], ['water'], ['water']]

/** Fake fetch serving list and detail endpoints for up to `total` synthetic Pokémon. */
export const createFakeFetch = ({ total = 151, failOnce = false } = {}) => {
  const calls = []
  let failed = false
  const fetchFn = async (url) => {
    calls.push(url)
    if (failOnce && !failed) {
      failed = true
      return { ok: false, status: 503, json: async () => ({}) }
    }
    const list = /\/pokemon\?offset=(\d+)&limit=(\d+)/.exec(url)
    if (list) {
      const offset = Number(list[1])
      const limit = Number(list[2])
      const results = []
      for (let id = offset + 1; id <= Math.min(offset + limit, total); id++) {
        results.push({ name: `p${id}`, url: `https://api.example/pokemon/${id}/` })
      }
      return { ok: true, status: 200, json: async () => ({ count: total, results }) }
    }
    const id = Number(/pokemon\/(\d+)\//.exec(url)[1])
    const name = NAMES[id - 1] ?? `pokemon-${id}`
    const types = TYPES[id - 1] ?? ['normal']
    return { ok: true, status: 200, json: async () => detailPayload(id, name, types) }
  }
  return { fetchFn, calls }
}
