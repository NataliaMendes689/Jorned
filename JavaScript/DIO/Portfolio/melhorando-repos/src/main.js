import { setupAccordions } from './accordion.js'
import { validateProfile } from './profile.js'
import { renderProfile } from './render.js'

/**
 * Busca e valida o JSON. Nunca lança: devolve { ok, profile } ou { ok: false, error },
 * com uma mensagem que pode ir direto para a tela.
 */
export async function loadProfile({ url = 'data/profile.json', fetchImpl = fetch, timeoutMs = 8000 } = {}) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeoutMs)
  try {
    const response = await fetchImpl(url, { signal: controller.signal })
    if (!response.ok) return { ok: false, error: `Não foi possível carregar o perfil (HTTP ${response.status}).` }
    const data = await response.json()
    const errors = validateProfile(data)
    if (errors.length > 0) return { ok: false, error: `Perfil inválido: ${errors.join('; ')}.` }
    return { ok: true, profile: data }
  } catch (error) {
    const reason = error?.name === 'AbortError' ? 'o servidor demorou demais' : 'falha de rede ou JSON malformado'
    return { ok: false, error: `Não foi possível carregar o perfil: ${reason}.` }
  } finally {
    clearTimeout(timer)
  }
}

/** Liga a página: acordeões, carregamento, estado de erro com "Tentar de novo". */
export async function start(doc = document, options = {}) {
  setupAccordions(doc)
  const status = doc.getElementById('status')
  const retry = doc.getElementById('retry')

  const run = async () => {
    doc.body.setAttribute('aria-busy', 'true')
    status.textContent = 'Carregando perfil...'
    retry.hidden = true
    const result = await loadProfile(options)
    doc.body.setAttribute('aria-busy', 'false')
    if (result.ok) {
      renderProfile(doc, result.profile)
      status.textContent = ''
    } else {
      status.textContent = result.error
      retry.hidden = false
    }
    return result
  }

  retry.addEventListener('click', run)
  return run()
}
