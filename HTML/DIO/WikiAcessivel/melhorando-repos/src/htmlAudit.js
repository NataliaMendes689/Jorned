import { existsSync } from 'node:fs';
import { dirname, resolve } from 'node:path';

/**
 * Zero-dependency HTML auditor for static pages.
 *
 * It tokenizes start/end tags (ignoring comments, <script> and <style> bodies)
 * and applies structural, semantic and accessibility rules. It does not build a
 * full DOM, so every rule relies only on tag order and attributes.
 */

/** Semantic elements taught in Module 3 that the article must use. */
export const SEMANTIC_TAGS = Object.freeze([
  'header', 'nav', 'main', 'article', 'section', 'aside', 'figure', 'figcaption', 'footer',
]);

/** Presentational tags removed from HTML5. */
export const DEPRECATED_TAGS = Object.freeze([
  'font', 'center', 'big', 'strike', 'tt', 'marquee', 'blink', 'frame', 'frameset', 'basefont',
]);

/** Accessible name that identifies the in-page table of contents. */
export const TOC_LABEL = /^neste artigo$/i;

const LANG_PATTERN = /^[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*$/;
const TAG_PATTERN =
  /<(\/?)([a-zA-Z][a-zA-Z0-9-]*)((?:\s+[^\s"'>/=]+(?:\s*=\s*(?:"[^"]*"|'[^']*'|[^\s"'=<>`]+))?)*)\s*\/?>/g;
const ATTR_PATTERN = /([^\s"'>/=]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+)))?/g;
const isLocal = (url) => url && !/^(https?:|data:|mailto:|tel:|\/\/|#)/i.test(url);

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

/**
 * Start tags nested inside the first element accepted by `isContainer`.
 * @param {ReturnType<typeof parseTags>} tags
 * @param {(tag: ReturnType<typeof parseTags>[number]) => boolean} isContainer
 */
export function tagsInside(tags, isContainer) {
  const start = tags.findIndex((tag) => !tag.closing && isContainer(tag));
  if (start < 0) return [];
  const { name } = tags[start];
  const inside = [];
  let depth = 1;
  for (const tag of tags.slice(start + 1)) {
    if (tag.name === name) depth += tag.closing ? -1 : 1;
    if (depth === 0) break;
    if (!tag.closing) inside.push(tag);
  }
  return inside;
}

/** @returns {string[]} hrefs of the links in the "Neste artigo" navigation. */
export function tocLinks(html) {
  return tagsInside(parseTags(html), (tag) => tag.name === 'nav' && TOC_LABEL.test(tag.attrs['aria-label'] ?? ''))
    .filter((tag) => tag.name === 'a').map((tag) => tag.attrs.href ?? '');
}

/** @returns {{level: number, id?: string}[]} headings inside <article>, in order. */
export function articleHeadings(html) {
  return tagsInside(parseTags(html), (tag) => tag.name === 'article')
    .filter((tag) => /^h[1-6]$/.test(tag.name))
    .map((tag) => ({ level: Number(tag.name[1]), id: tag.attrs.id }));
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
  const tags = parseTags(html);
  const starts = tags.filter((tag) => !tag.closing);
  const all = (name) => starts.filter((tag) => tag.name === name);

  if (!/^\s*<!doctype html>/i.test(html)) report('doctype', 'O documento deve começar com <!DOCTYPE html>.');

  const metas = all('meta');
  if (!metas.some((meta) => meta.attrs.charset?.toLowerCase() === 'utf-8')) {
    report('meta-charset', 'Declare <meta charset="UTF-8">.');
  }
  if (!metas.some((meta) => meta.attrs.name === 'viewport')) {
    report('meta-viewport', 'Declare <meta name="viewport"> para telas móveis.');
  }
  if (!innerText(html, 'title')) report('title', 'A página precisa de um <title> não vazio.');

  auditLang(all, starts, report);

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
    const rel = (link.attrs.rel ?? '').split(/\s+/);
    if (link.attrs.target === '_blank' && !(rel.includes('noopener') && rel.includes('noreferrer'))) {
      report('blank-target-rel', `O link ${link.attrs.href} usa target="_blank" sem rel="noopener noreferrer".`);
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

  auditLandmarks(all, report);
  auditToc(html, starts, report);
  auditFootnotes(tags, all, report);
  auditTables(tags, all, report);

  for (const frame of all('iframe')) {
    if (!frame.attrs.title?.trim()) report('iframe-title', `<iframe src="${frame.attrs.src}"> precisa de title.`);
  }

  if (options.currentPage) auditNavigation(starts, report, options.currentPage);

  return issues;
}

/** <html lang> is mandatory and every lang value must be a well-formed language tag. */
function auditLang(all, starts, report) {
  if (!all('html')[0]?.attrs.lang) report('lang-attr', 'A tag <html> precisa do atributo lang.');
  for (const tag of starts.filter((candidate) => 'lang' in candidate.attrs)) {
    if (!LANG_PATTERN.test(tag.attrs.lang)) report('lang-attr', `lang="${tag.attrs.lang}" em <${tag.name}> não é um código de idioma válido.`);
  }
}

/** One <main>; when there are several <nav>, each needs a distinct accessible name. */
function auditLandmarks(all, report) {
  const mains = all('main').length;
  if (mains !== 1) report('landmark-unique', `A página deve ter exatamente um <main> (encontrados: ${mains}).`);
  const navs = all('nav');
  if (navs.length < 2) return;
  const names = navs.map((nav) => (nav.attrs['aria-label'] ?? nav.attrs['aria-labelledby'] ?? '').trim());
  if (names.some((name) => !name)) report('landmark-unique', 'Com mais de um <nav>, todos precisam de aria-label ou aria-labelledby.');
  const named = names.filter(Boolean);
  if (new Set(named).size !== named.length) report('landmark-unique', 'Dois <nav> usam o mesmo rótulo.');
}

/** Every link in the "Neste artigo" navigation must target the id of a heading. */
function auditToc(html, starts, report) {
  const headingIds = new Set(starts.filter((tag) => /^h[1-6]$/.test(tag.name) && tag.attrs.id).map((tag) => tag.attrs.id));
  for (const href of tocLinks(html)) {
    if (!href.startsWith('#') || !headingIds.has(decodeURIComponent(href.slice(1)))) {
      report('toc-anchors', `O índice "Neste artigo" aponta para ${href || '(vazio)'}, que não é o id de um título.`);
    }
  }
}

/** A link opened right after <sup> is a footnote call: it needs an id, a target note and a back-link to itself. */
function auditFootnotes(tags, all, report) {
  const ids = new Set(tags.filter((tag) => !tag.closing && tag.attrs.id).map((tag) => tag.attrs.id));
  const backLinks = new Set(all('a').map((tag) => tag.attrs.href));
  tags.forEach((tag, position) => {
    const previous = tags[position - 1];
    if (tag.closing || tag.name !== 'a' || previous?.name !== 'sup' || previous.closing) return;
    const href = tag.attrs.href ?? '';
    if (!href.startsWith('#') || !ids.has(href.slice(1))) {
      report('footnote-backlinks', `A chamada de nota ${href || '(sem href)'} não aponta para uma nota existente.`);
    }
    if (!tag.attrs.id) report('footnote-backlinks', `A chamada de nota ${href} precisa de id para receber o link de volta.`);
    else if (!backLinks.has(`#${tag.attrs.id}`)) report('footnote-backlinks', `A nota de ${href} não tem link de volta para #${tag.attrs.id}.`);
  });
}

/** Data tables need a <caption> and header cells that declare their axis. */
function auditTables(tags, all, report) {
  tags.forEach((tag, position) => {
    if (tag.closing || tag.name !== 'table') return;
    if (tags[position + 1]?.name !== 'caption') report('table-caption', '<table> precisa de <caption> como primeiro filho.');
  });
  for (const cell of all('th')) {
    if (!['col', 'row', 'colgroup', 'rowgroup'].includes(cell.attrs.scope)) {
      report('table-scope', '<th> precisa de scope (col ou row).');
    }
  }
}

/** Exactly one navigation link must carry aria-current="page" and point to the current file. */
function auditNavigation(starts, report, currentPage) {
  const current = starts.filter((tag) => tag.name === 'a' && tag.attrs['aria-current'] === 'page').map((tag) => tag.attrs.href);
  if (current.length !== 1 || current[0] !== currentPage) {
    report('nav-aria-current', `O menu deve marcar aria-current="page" apenas em ${currentPage} (encontrado: ${current.join(', ') || 'nenhum'}).`);
  }
}

function missingLocalFiles(html, pageFile, select, rule, label) {
  return parseTags(html)
    .filter((tag) => !tag.closing && select(tag))
    .map((tag) => (tag.name === 'link' ? tag.attrs.href : tag.attrs.src))
    .filter((url) => isLocal(url) && !existsSync(resolve(dirname(pageFile), decodeURIComponent(url.split(/[?#]/)[0]))))
    .map((url) => ({ rule, message: `${label} ${url} não existe no disco.` }));
}

/** Local <img src> files that do not exist next to the page. */
export function findMissingImageFiles(html, pageFile) {
  return missingLocalFiles(html, pageFile, (tag) => tag.name === 'img', 'image-file-exists', 'A imagem');
}

/** Local <link rel="stylesheet"> files that do not exist next to the page. */
export function findMissingStylesheets(html, pageFile) {
  return missingLocalFiles(html, pageFile,
    (tag) => tag.name === 'link' && (tag.attrs.rel ?? '').split(/\s+/).includes('stylesheet'), 'css-file-exists', 'A folha de estilo');
}
