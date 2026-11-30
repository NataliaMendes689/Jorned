import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { access, readFile } from 'node:fs/promises';
import {
  COURSE_TAGS, RESEARCHED_TAGS, auditDocument, findMissingTags, parseTags,
} from '../src/htmlAudit.js';

const firstDelivery = await readFile(new URL('../../DesafioWebsite/index.html', import.meta.url), 'utf8');
const improved = await readFile(new URL('../site/index.html', import.meta.url), 'utf8');

describe('primeira entrega (DesafioWebsite)', () => {
  it('uses every tag required by the challenge, including <font>', () => {
    assert.deepEqual(findMissingTags(firstDelivery, [...COURSE_TAGS, ...RESEARCHED_TAGS]), []);
  });

  it('keeps only the two known findings that the advanced version fixes', () => {
    const rules = auditDocument(firstDelivery, { allowDeprecated: true }).map((issue) => issue.rule);
    assert.deepEqual(rules, ['heading-order', 'blank-target-rel']);
  });

  it('reports <font> as deprecated under the strict HTML5 rules', () => {
    const rules = auditDocument(firstDelivery).map((issue) => issue.rule);
    assert.ok(rules.includes('deprecated-tag'));
  });
});

describe('versão avançada (melhorando-repos/site)', () => {
  it('uses every course tag plus <del> and <abbr>', () => {
    const required = [...COURSE_TAGS, ...RESEARCHED_TAGS.filter((tag) => tag !== 'font')];
    assert.deepEqual(findMissingTags(improved, required), []);
  });

  it('passes every audit rule, with no deprecated tags', () => {
    assert.deepEqual(auditDocument(improved), []);
  });

  it('uses HTML5 landmarks and a skip link', () => {
    const tags = parseTags(improved);
    for (const landmark of ['header', 'nav', 'main', 'article', 'section', 'footer']) {
      assert.ok(tags.some((tag) => tag.name === landmark), `missing <${landmark}>`);
    }
    const skip = tags.find((tag) => tag.attrs.class === 'skip-link');
    assert.equal(skip?.attrs.href, '#conteudo');
  });

  it('links an existing stylesheet that replaces <font> with a CSS class', async () => {
    const stylesheet = parseTags(improved).find((tag) => tag.name === 'link' && tag.attrs.rel === 'stylesheet');
    const cssUrl = new URL(`../site/${stylesheet.attrs.href}`, import.meta.url);
    await access(cssUrl);
    const css = await readFile(cssUrl, 'utf8');
    assert.match(css, /\.legacy-font\s*\{/);
    assert.match(css, /prefers-color-scheme:\s*dark/);
    assert.match(improved, /class="legacy-font"/);
  });

  it('cites the source of the blockquote', () => {
    const quote = parseTags(improved).find((tag) => tag.name === 'blockquote');
    assert.match(quote.attrs.cite, /^https:\/\//);
  });
});
