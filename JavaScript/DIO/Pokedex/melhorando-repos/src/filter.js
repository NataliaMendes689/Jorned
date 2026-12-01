const normalize = (text) => text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase().trim()

/**
 * Filters the loaded Pokémon by name fragment or number and by type.
 * The query "25", "#25" or "#025" matches number 25; anything else matches the name.
 */
export const filterPokemons = (pokemons, { query = '', type = '' } = {}) => {
  const wanted = normalize(query).replace(/^#/, '')
  const asNumber = /^\d+$/.test(wanted) ? Number(wanted) : null

  return pokemons.filter((pokemon) => {
    const matchesType = !type || pokemon.types.includes(type)
    const matchesQuery =
      !wanted || (asNumber !== null ? pokemon.number === asNumber : normalize(pokemon.name).includes(wanted))
    return matchesType && matchesQuery
  })
}

/** Distinct types present in the loaded list, in alphabetical order. */
export const availableTypes = (pokemons) => [...new Set(pokemons.flatMap((pokemon) => pokemon.types))].sort()
