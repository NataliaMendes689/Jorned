/**
 * Structural checks for a single page, based on a lightweight tag tokenizer.
 * Each check returns human-readable issues; an empty list means the page passes.
 */

const TAG = /<(\/?)([a-zA-Z][a-zA-Z0-9-]*)([^>]*)>/g;
const ATTR = /([^\s"'=/>]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>]+)))?/g;

/** Regions that always need an accessible name in this page. */
const NAMED_REGIONS = Object.freeze(['nav', 'section', 'aside']);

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

/**
 * Landmark rules: one <header> and one <main>, at least one <nav>, and every nav, section and aside
 * named by aria-label or by an aria-labelledby that points to an existing id.
 * @param {string} html
 * @returns {string[]}
 */
export function checkLandmarks(html) {
  const tags = startTags(html);
  const ids = new Set(tags.map((t) => t.attrs.id).filter(Boolean));
  const issues = [];
  for (const name of ['header', 'main']) {
    const count = tags.filter((t) => t.name === name).length;
    if (count !== 1) issues.push(`a página deve ter exatamente um <${name}> (encontrados: ${count})`);
  }
  if (!tags.some((t) => t.name === 'nav')) issues.push('a página não tem <nav>');
  for (const t of tags.filter((tag) => NAMED_REGIONS.includes(tag.name))) {
    const ref = t.attrs['aria-labelledby'];
    if (ref !== undefined && !ids.has(ref)) issues.push(`<${t.name}> aponta aria-labelledby="${ref}" para um id inexistente`);
    else if (!ref && !t.attrs['aria-label']?.trim()) issues.push(`<${t.name}> sem nome acessível (aria-label ou aria-labelledby)`);
  }
  return issues;
}

/**
 * Viewport rules: a meta viewport with width=device-width and initial-scale=1,
 * and no user-scalable=no or maximum-scale that would block pinch zoom (WCAG 1.4.4).
 * @param {string} html
 * @returns {string[]}
 */
export function checkViewport(html) {
  const meta = startTags(html).find((t) => t.name === 'meta' && t.attrs.name === 'viewport');
  if (!meta) return ['a página não tem <meta name="viewport">'];
  const settings = Object.fromEntries((meta.attrs.content ?? '').split(',').map((part) => part.split('=').map((s) => s.trim())));
  const issues = [];
  if (settings.width !== 'device-width') issues.push('o viewport deve declarar width=device-width');
  if (Number(settings['initial-scale']) !== 1) issues.push('o viewport deve declarar initial-scale=1');
  if (settings['user-scalable'] === 'no' || 'maximum-scale' in settings) issues.push('o viewport não pode bloquear o zoom (user-scalable=no ou maximum-scale)');
  return issues;
}
