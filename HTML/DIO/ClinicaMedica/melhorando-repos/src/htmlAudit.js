import { existsSync } from 'node:fs';
import { dirname, resolve } from 'node:path';

/**
 * Zero-dependency HTML auditor for static pages.
 *
 * It tokenizes start/end tags (ignoring comments, <script> and <style> bodies)
 * and applies structural, semantic and accessibility rules. It does not build a
 * full DOM, so every rule relies only on tag order and attributes.
 */

/** Tags taught in the Module 2 classes: text, lists, links, media, tables, forms and iframes. */
export const COURSE_TAGS = Object.freeze([
  'h1', 'h2', 'p', 'strong', 'ul', 'ol', 'li', 'a', 'blockquote', 'img',
  'table', 'thead', 'tbody', 'tr', 'th', 'td',
  'form', 'label', 'input', 'textarea', 'iframe',
]);

/** Presentational tags removed from HTML5 that the improved page must not use. */
export const DEPRECATED_TAGS = Object.freeze([
  'font', 'center', 'big', 'strike', 'tt', 'marquee', 'blink', 'frame', 'frameset', 'basefont',
]);

const TAG_PATTERN =
  /<(\/?)([a-zA-Z][a-zA-Z0-9-]*)((?:\s+[^\s"'>/=]+(?:\s*=\s*(?:"[^"]*"|'[^']*'|[^\s"'=<>`]+))?)*)\s*\/?>/g;
const ATTR_PATTERN = /([^\s"'>/=]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+)))?/g;

function blankOut(text) {
  return text.replace(/[^\n]/g, ' ');
}

function stripNonMarkup(html) {
  return html
    .replace(/<!--[\s\S]*?-->/g, blankOut)
    .replace(/(<(script|style)\b[^>]*>)([\s\S]*?)(<\/\2>)/gi,
      (_, open, _name, body, close) => open + blankOut(body) + close);
}

function parseAttributes(source) {
  const attrs = {};
  for (const [, name, doubleQuoted, singleQuoted, bare] of source.matchAll(ATTR_PATTERN)) {
    attrs[name.toLowerCase()] = doubleQuoted ?? singleQuoted ?? bare ?? '';
  }
  return attrs;
}

/**
 * Tokenizes the document into start and end tags, in source order.
 * @param {string} html
 * @returns {{name: string, closing: boolean, attrs: Record<string, string>, index: number}[]}
 */
export function parseTags(html) {
  const tags = [];
  for (const match of stripNonMarkup(html).matchAll(TAG_PATTERN)) {
    tags.push({
      name: match[2].toLowerCase(),
      closing: match[1] === '/',
      attrs: parseAttributes(match[3] ?? ''),
      index: match.index,
    });
  }
  return tags;
}

/** @returns {Set<string>} distinct start-tag names used in the document. */
export function collectTagNames(html) {
  return new Set(parseTags(html).filter((tag) => !tag.closing).map((tag) => tag.name));
}

/** @returns {string[]} required tags that do not appear in the document. */
export function findMissingTags(html, required) {
  const used = collectTagNames(html);
  return [...new Set(required)].filter((tag) => !used.has(tag));
}

function innerText(html, tagName) {
  const match = new RegExp(`<${tagName}\\b[^>]*>([\\s\\S]*?)</${tagName}>`, 'i').exec(html);
  return match ? match[1].replace(/<[^>]+>/g, '').trim() : '';
}

/**
 * Runs every rule and returns the list of violations.
 * @param {string} html
 * @param {{allowDeprecated?: boolean, currentPage?: string}} [options] currentPage enables the nav-aria-current rule.
 * @returns {{rule: string, message: string}[]}
 */
export function auditDocument(html, options = {}) {
  const issues = [];
  const report = (rule, message) => issues.push({ rule, message });
  const starts = parseTags(html).filter((tag) => !tag.closing);
  const all = (name) => starts.filter((tag) => tag.name === name);

  if (!/^\s*<!doctype html>/i.test(html)) report('doctype', 'O documento deve começar com <!DOCTYPE html>.');

  if (!all('html')[0]?.attrs.lang) report('html-lang', 'A tag <html> precisa do atributo lang.');

  const metas = all('meta');
  if (!metas.some((meta) => meta.attrs.charset?.toLowerCase() === 'utf-8')) {
    report('meta-charset', 'Declare <meta charset="UTF-8">.');
  }
  if (!metas.some((meta) => meta.attrs.name === 'viewport')) {
    report('meta-viewport', 'Declare <meta name="viewport"> para telas móveis.');
  }

  if (!innerText(html, 'title')) report('title', 'A página precisa de um <title> não vazio.');

  const h1Count = all('h1').length;
  if (h1Count !== 1) report('single-h1', `A página deve ter exatamente um <h1> (encontrados: ${h1Count}).`);

  let previousLevel = 0;
  for (const heading of starts.filter((tag) => /^h[1-6]$/.test(tag.name))) {
    const level = Number(heading.name[1]);
    if (previousLevel && level > previousLevel + 1) {
      report('heading-order', `<${heading.name}> aparece depois de <h${previousLevel}> e pula níveis.`);
    }
    previousLevel = level;
  }

  if (!options.allowDeprecated) {
    for (const tag of starts.filter((candidate) => DEPRECATED_TAGS.includes(candidate.name))) {
      report('deprecated-tag', `<${tag.name}> é obsoleta no HTML5; use CSS.`);
    }
  }

  for (const abbr of all('abbr')) {
    if (!abbr.attrs.title?.trim()) report('abbr-title', '<abbr> precisa de title com a expansão da sigla.');
  }

  for (const link of all('a')) {
    if (!('href' in link.attrs)) report('anchor-href', '<a> sem href não é navegável.');
    if (link.attrs.target === '_blank' && !(link.attrs.rel ?? '').split(/\s+/).includes('noopener')) {
      report('blank-target-rel', `O link ${link.attrs.href} usa target="_blank" sem rel="noopener".`);
    }
  }

  for (const image of all('img')) {
    if (!('alt' in image.attrs)) report('img-alt', `<img src="${image.attrs.src}"> precisa de alt.`);
  }

  const idCounts = new Map();
  for (const tag of starts.filter((candidate) => candidate.attrs.id)) {
    idCounts.set(tag.attrs.id, (idCounts.get(tag.attrs.id) ?? 0) + 1);
  }
  for (const [id, count] of idCounts) {
    if (count > 1) report('duplicate-id', `O id "${id}" aparece ${count} vezes.`);
  }

  for (const link of all('a').filter((tag) => /^#.+/.test(tag.attrs.href ?? ''))) {
    const target = decodeURIComponent(link.attrs.href.slice(1));
    if (!idCounts.has(target)) report('broken-fragment', `O link ${link.attrs.href} aponta para um id inexistente.`);
  }

  for (const element of starts.filter((tag) => tag.attrs['aria-labelledby'])) {
    for (const id of element.attrs['aria-labelledby'].split(/\s+/)) {
      if (!idCounts.has(id)) report('aria-labelledby', `aria-labelledby="${id}" aponta para um id inexistente.`);
    }
  }

  auditForms(all, starts, report, idCounts);
  auditTables(all, report);

  for (const frame of all('iframe')) {
    if (!frame.attrs.title?.trim()) report('iframe-title', `<iframe src="${frame.attrs.src}"> precisa de title.`);
  }

  if (options.currentPage) auditNavigation(starts, report, options.currentPage);

  return issues;
}

const LABELLABLE_SKIP = new Set(['hidden', 'submit', 'reset', 'button', 'image']);

/** Every visible control needs a <label for>, aria-label or aria-labelledby. */
function auditForms(all, starts, report, idCounts) {
  const labelTargets = new Set(all('label').map((label) => label.attrs.for).filter(Boolean));
  const controls = starts.filter((tag) =>
    (tag.name === 'input' && !LABELLABLE_SKIP.has((tag.attrs.type ?? 'text').toLowerCase()))
    || tag.name === 'textarea' || tag.name === 'select');
  for (const control of controls) {
    const named = (control.attrs.id && labelTargets.has(control.attrs.id))
      || control.attrs['aria-label']?.trim() || control.attrs['aria-labelledby'];
    if (!named) report('input-label', `O campo "${control.attrs.name ?? control.name}" não tem <label> associado.`);
  }
  for (const label of all('label')) {
    if (label.attrs.for && !idCounts.has(label.attrs.for)) {
      report('label-for', `<label for="${label.attrs.for}"> aponta para um id inexistente.`);
    }
  }
}

/** Header cells must declare which axis they describe. */
function auditTables(all, report) {
  for (const cell of all('th')) {
    if (!['col', 'row', 'colgroup', 'rowgroup'].includes(cell.attrs.scope)) {
      report('table-scope', '<th> precisa de scope (col ou row).');
    }
  }
}

/** Exactly one link inside <nav> must carry aria-current="page" and point to the current file. */
function auditNavigation(starts, report, currentPage) {
  let inNav = false;
  const current = [];
  for (const tag of starts) {
    if (tag.name === 'nav') inNav = true;
    if (inNav && tag.name === 'a' && tag.attrs['aria-current'] === 'page') current.push(tag.attrs.href);
  }
  if (current.length !== 1 || current[0] !== currentPage) {
    report('nav-aria-current', `O menu deve marcar aria-current="page" apenas em ${currentPage} (encontrado: ${current.join(', ') || 'nenhum'}).`);
  }
}

/**
 * Lists local <img src> files that do not exist next to the page.
 * @param {string} html
 * @param {string} pageFile absolute path of the HTML file
 * @returns {{rule: string, message: string}[]}
 */
export function findMissingImageFiles(html, pageFile) {
  return parseTags(html)
    .filter((tag) => !tag.closing && tag.name === 'img' && tag.attrs.src && !/^(https?:|data:|\/\/)/.test(tag.attrs.src))
    .filter((tag) => !existsSync(resolve(dirname(pageFile), decodeURIComponent(tag.attrs.src))))
    .map((tag) => ({ rule: 'image-file-exists', message: `A imagem ${tag.attrs.src} não existe no disco.` }));
}

/** @returns {string[]} the distinct <img src> values, used for cross-page checks. */
export function collectImageSources(html) {
  return parseTags(html).filter((tag) => !tag.closing && tag.name === 'img').map((tag) => tag.attrs.src);
}
