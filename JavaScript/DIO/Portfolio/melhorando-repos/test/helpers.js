import { readFileSync } from 'node:fs'
import { JSDOM } from 'jsdom'

const root = new URL('../', import.meta.url)

export const readProfile = () => JSON.parse(readFileSync(new URL('data/profile.json', root), 'utf8'))

/** Documento criado a partir do index.html real, sem executar scripts. */
export function pageDocument() {
  const html = readFileSync(new URL('index.html', root), 'utf8')
  return new JSDOM(html).window.document
}

export const jsonResponse = (body, status = 200) => ({
  ok: status >= 200 && status < 300,
  status,
  json: async () => body,
})
