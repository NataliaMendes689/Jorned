/**
 * Product links for printed QR Codes: only http(s), no embedded credentials,
 * and UTM parameters so sales from the printed material show up in analytics.
 */

const SLUG = /^[a-z0-9]+(?:[-_][a-z0-9]+)*$/;

/**
 * Validates a product URL and adds campaign parameters, keeping the existing query.
 * @param {string} url
 * @param {{campaign?: string, source?: string, medium?: string}} [utm]
 * @returns {string}
 */
export function buildProductLink(url, { campaign, source = 'qrcode', medium = 'impresso' } = {}) {
  let parsed;
  try {
    parsed = new URL(String(url).trim());
  } catch {
    throw new TypeError(`link inválido: "${url}"`);
  }
  if (!['http:', 'https:'].includes(parsed.protocol)) throw new TypeError(`use um link http ou https (recebido ${parsed.protocol})`);
  if (parsed.username || parsed.password) throw new TypeError('o link não pode conter usuário ou senha');
  if (campaign === undefined) return parsed.href;
  for (const [name, value] of Object.entries({ campaign, source, medium })) {
    if (!SLUG.test(value)) throw new TypeError(`utm_${name} deve usar letras minúsculas, números, - ou _ (recebido "${value}")`);
  }
  parsed.searchParams.set('utm_source', source);
  parsed.searchParams.set('utm_medium', medium);
  parsed.searchParams.set('utm_campaign', campaign);
  return parsed.href;
}

/** True when the link is served over plain http, which some phone cameras flag as unsafe. */
export const isInsecure = (link) => new URL(link).protocol === 'http:';
