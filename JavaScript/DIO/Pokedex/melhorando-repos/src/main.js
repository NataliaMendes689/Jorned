import { startApp } from './app.js'
import { createPokeApi } from './pokeApi.js'

startApp({ doc: document, api: createPokeApi() })
