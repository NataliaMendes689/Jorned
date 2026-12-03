/**
 * Structural checks for a single landing page, based on a lightweight tag tokenizer.
 * Each check returns human-readable issues; an empty list means the page passes.
 */

const TAG = /<(\/?)([a-zA-Z][a-zA-Z0-9-]*)([^>]*)>/g;
const ATTR = /([^\s"'=/>]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>]+)))?/g;

/**
 * Start tags of the document with their attributes, in source order (comments ignored).
 * @param {string} html
 * @returns {{name: string, attrs: Record<string, string>}[]}
 */
export function startTags(html) {
  const source = html.replace(/<!--[\s\S]*?-->/g, '');
  return [...source.matchAll(TAG)].filter((m) => !m[1]).map((m) => ({
    name: m[2].toLowerCase(),
    attrs: Object.fromEntries([...m[3].matchAll(ATTR)].map(([, k, d, s, b]) => [k.toLowerCase(), d ?? s ?? b ?? ''])),
  }));
}

/**
 * Page rules: pt-BR language, a single h1, alt text on images, fragment links that resolve,
 * labelled form fields, explicit button types, accessible names on icon buttons and safe external links.
 * @param {string} html
 * @returns {string[]}
 */
export function checkPage(html) {
  const tags = startTags(html);
  const issues = [];
  const ids = new Set(tags.map((t) => t.attrs.id).filter(Boolean));
  const labelled = new Set(tags.filter((t) => t.name === 'label').map((t) => t.attrs.for));

  if (tags.find((t) => t.name === 'html')?.attrs.lang !== 'pt-BR') issues.push('<html> deve declarar lang="pt-BR"');
  const h1 = tags.filter((t) => t.name === 'h1').length;
  if (h1 !== 1) issues.push(`a página deve ter exatamente um <h1> (encontrados: ${h1})`);
  for (const t of tags) {
    if (t.name === 'img' && !('alt' in t.attrs)) issues.push(`<img src="${t.attrs.src}"> sem alt`);
    if (t.name === 'a' && t.attrs.href?.startsWith('#') && t.attrs.href.length > 1 && !ids.has(t.attrs.href.slice(1))) {
      issues.push(`âncora ${t.attrs.href} não aponta para nenhum id`);
    }
    if (t.name === 'a' && t.attrs.target === '_blank' && !/\bnoopener\b/.test(t.attrs.rel ?? '')) {
      issues.push(`link ${t.attrs.href} abre nova aba sem rel="noopener"`);
    }
    if (['input', 'select', 'textarea'].includes(t.name) && t.attrs.type !== 'hidden' && !labelled.has(t.attrs.id)) {
      issues.push(`campo ${t.attrs.name ?? t.name} sem <label for>`);
    }
    if (t.name === 'button' && !t.attrs.type) issues.push('<button> sem type explícito');
  }
  for (const [, attrs, inner] of html.matchAll(/<button\b([^>]*)>([\s\S]*?)<\/button>/g)) {
    const text = inner.replace(/<[^>]*>/g, '').trim();
    if (!text && !/\baria-label="[^"]+"/.test(attrs)) issues.push('<button> sem texto nem aria-label');
  }
  return issues;
}
