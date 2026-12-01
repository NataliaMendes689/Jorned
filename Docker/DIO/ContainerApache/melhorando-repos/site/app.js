const statusEl = document.getElementById('status')
const button = document.getElementById('verificar')

/** Asks the server's health endpoint and shows the result in a live region. */
async function checkHealth() {
  statusEl.textContent = 'Verificando...'
  delete statusEl.dataset.state
  try {
    const response = await fetch('/health', { cache: 'no-store' })
    const body = (await response.text()).trim()
    const healthy = response.ok && body === 'ok'
    statusEl.dataset.state = healthy ? 'ok' : 'fail'
    statusEl.textContent = healthy
      ? `Servidor saudável (HTTP ${response.status}) às ${new Date().toLocaleTimeString('pt-BR')}`
      : `Resposta inesperada (HTTP ${response.status})`
  } catch {
    statusEl.dataset.state = 'fail'
    statusEl.textContent = 'Não foi possível falar com o servidor.'
  }
}

button.addEventListener('click', checkHealth)
checkHealth()
