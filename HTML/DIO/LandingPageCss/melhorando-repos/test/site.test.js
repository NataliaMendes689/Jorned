import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { readFile } from 'node:fs/promises';
import { auditCss, readTokens } from '../src/cssAudit.js';
import { checkLandingPage, startTags } from '../src/htmlChecks.js';
import { contrastRatio } from '../src/contrast.js';

const SITE = new URL('../site/', import.meta.url);
const FIRST = new URL('../../DesafioLandingPage/', import.meta.url);
const read = (base, file) => readFile(new URL(file, base), 'utf8');

const pages = { 'index.html': await read(SITE, 'index.html'), 'obrigado.html': await read(SITE, 'obrigado.html') };
const css = await read(SITE, 'styles.css');
const tokens = readTokens(css);
const firstHtml = await read(FIRST, 'index.html');
const firstCss = await read(FIRST, 'assets/css/styles.css');

/** Text/background pairs used by the page and the minimum WCAG ratio each needs. */
const PAIRS = [
  ['text', 'bg', 4.5], ['text', 'surface', 4.5], ['text', 'surface-2', 4.5],
  ['muted', 'bg', 4.5], ['muted', 'surface', 4.5], ['muted', 'surface-2', 4.5],
  ['accent', 'bg', 4.5], ['accent', 'surface', 4.5], ['accent', 'surface-2', 4.5],
  ['on-accent', 'accent', 4.5], ['danger', 'bg', 3], ['focus', 'bg', 3], ['focus', 'surface', 3],
  ['accent-deep', 'bg', 3],
];

describe('versão avançada', () => {
  it('passes the page checks and the CSS audit', () => {
    for (const [file, html] of Object.entries(pages)) assert.deepEqual(checkLandingPage(html), [], file);
    assert.deepEqual(auditCss(css), []);
  });

  it('keeps every text/background token pair above its WCAG minimum', () => {
    for (const [fg, bg, min] of PAIRS) {
      const ratio = contrastRatio(tokens[fg], tokens[bg]);
      assert.ok(ratio >= min, `${fg} sobre ${bg}: ${ratio.toFixed(2)} < ${min}`);
    }
  });

  it('references only images and stylesheets that exist', () => {
    const refs = Object.values(pages).flatMap((html) => startTags(html)
      .flatMap((t) => [t.name === 'img' && t.attrs.src, t.name === 'link' && t.attrs.href]).filter(Boolean));
    const urls = [...css.matchAll(/url\("([^"]+)"\)/g)].map((m) => m[1]);
    for (const ref of [...refs, ...urls]) assert.ok(existsSync(new URL(ref, SITE)), ref);
  });

  it('links the header navigation to the page sections, in order', () => {
    const nav = /<nav[\s\S]*?<\/nav>/.exec(pages['index.html'])[0];
    assert.deepEqual([...nav.matchAll(/href="#([^"]+)"/g)].map((m) => m[1]), ['modulos', 'carreira', 'inscricao']);
  });

  it('turns the call to action into a link to the signup form', () => {
    assert.match(pages['index.html'], /<a class="button" href="#inscricao">Quero me inscrever<\/a>/);
    assert.match(pages['index.html'], /<form class="signup" action="obrigado.html" method="get">/);
    assert.match(pages['index.html'], /<input id="email" name="email" type="email" autocomplete="email" required/);
  });

  it('lists the three modules as an ordered list with headings', () => {
    const list = /<ol class="modules">[\s\S]*?<\/ol>/.exec(pages['index.html'])[0];
    assert.equal(list.match(/<li class="module">/g).length, 3);
    assert.equal(list.match(/<h3 /g).length, 3);
  });

  it('keeps a solid-color fallback before the gradient text', () => {
    const fallback = css.indexOf('color: var(--accent);\n}', css.indexOf('.gradient-text {'));
    assert.ok(fallback > 0 && fallback < css.indexOf('@supports (background-clip: text)'));
  });
});

describe('primeira entrega', () => {
  it('keeps the official template classes and copy', () => {
    for (const hook of ['class="banner"', 'class="banner-content"', 'class="logo"', 'id="course-content"',
      'class="modules-list"', 'id="transform-world"', 'id="professional-challenges"', 'class="dio-logo"']) {
      assert.ok(firstHtml.includes(hook), hook);
    }
    assert.match(firstHtml, /<h1>Trilha de CSS da DIO<\/h1>/);
    assert.equal(firstHtml.match(/<div class="module">/g).length, 3);
  });

  it('implements the Figma gradient title with background-clip', () => {
    assert.match(firstCss, /-webkit-background-clip: text;\s*background-clip: text;/);
  });

  it('shows what the improved version fixes', () => {
    const found = new Set(auditCss(firstCss).map((issue) => issue.rule));
    assert.deepEqual([...found].sort(), ['fixed-background', 'fixed-width', 'gradient-text', 'raw-color']);
    assert.deepEqual(checkLandingPage(firstHtml), ['<button> sem type explícito']);
  });
});
