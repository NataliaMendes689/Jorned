import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { MAX_FIXED_WIDTH_PX, RULES, auditCss, checkGridLayouts, parseCss, readThemeTokens, valuesFor } from '../src/cssAudit.js';

const rulesOf = (css, options) => auditCss(css, options).map((issue) => issue.rule);

describe('parseCss', () => {
  it('keeps selectors, declarations and the enclosing at-rules', () => {
    const rules = parseCss(`
      @import url("reset.css");
      /* comentário { ignorado } */
      a,
      b { color: red; }
      @container conteudo (width >= 46rem) { @supports (display: grid) { .x { display: grid; gap: 1rem } } }
    `);
    assert.deepEqual(rules, [
      { selector: 'a, b', declarations: [{ property: 'color', value: 'red' }], context: [] },
      {
        selector: '.x',
        declarations: [{ property: 'display', value: 'grid' }, { property: 'gap', value: '1rem' }],
        context: ['@container conteudo (width >= 46rem)', '@supports (display: grid)'],
      },
    ]);
  });

  it('tolerates a stray closing brace', () => {
    assert.deepEqual(parseCss('} b { top: 0 }'), [{ selector: 'b', declarations: [{ property: 'top', value: '0' }], context: [] }]);
  });
});

describe('readThemeTokens', () => {
  it('reads light tokens and overrides them with the dark scheme', () => {
    const css = `:root { --bg: #fff; --texto: #000; color: red }
      @media (prefers-color-scheme: dark) { :root { --bg: #000 } }
      @media print { :root { --bg: #ccc } }
      @media (prefers-color-scheme: dark) { @supports (color: red) { :root { --texto: #111 } } }
      .x { --y: 1 }`;
    assert.deepEqual(readThemeTokens(css), {
      light: { bg: '#fff', texto: '#000' },
      dark: { bg: '#000', texto: '#000' },
    });
  });
});

describe('valuesFor', () => {
  it('collects a property from every rule whose selector list names the selector', () => {
    const rules = parseCss('.a { display: grid } .b, .a { display: none } .a .c { display: flex } .ab { display: block }');
    assert.deepEqual(valuesFor(rules, '.a', 'display'), ['grid', 'none']);
  });
});

describe('auditCss', () => {
  it('exposes every rule name', () => {
    assert.deepEqual(RULES, ['fixed-width', 'raw-color', 'px-font-size', 'important', 'focus-outline', 'grid-first', 'motion']);
  });

  it('flags widths wider than the smallest viewport and accepts fluid ones', () => {
    assert.deepEqual(rulesOf(`.a { width: ${MAX_FIXED_WIDTH_PX + 1}px }`), ['fixed-width']);
    assert.deepEqual(rulesOf('.a { min-width: 600.5px }'), ['fixed-width']);
    assert.deepEqual(rulesOf(`.a { width: ${MAX_FIXED_WIDTH_PX}px } .b { width: min(100%, 40rem) } .c { height: 900px }`), []);
  });

  it('requires color literals to live in :root tokens', () => {
    assert.deepEqual(rulesOf('.a { color: #33a8db } .b { background: rgba(0, 0, 0, .5) }'), ['raw-color', 'raw-color']);
    assert.deepEqual(rulesOf(':root { --a: #fff } .a { color: var(--a); --local: #000 }'), []);
  });

  it('rejects pixel font sizes and !important', () => {
    assert.deepEqual(rulesOf('.a { font-size: 14px } .b { font-size: clamp(1rem, 2vw, 2rem) }'), ['px-font-size']);
    assert.deepEqual(rulesOf('.a { top: 0 !important }'), ['important']);
  });

  it('rejects removing the focus outline but allows :focus-visible styling', () => {
    assert.deepEqual(rulesOf('a:focus { outline: none } b:focus { outline: 0 }'), ['focus-outline', 'focus-outline']);
    assert.deepEqual(rulesOf('a:focus-visible { outline: none } a:focus { top: 0 } a:hover { outline: none }'), []);
  });

  it('grid-first: rejects grids emulated with flex-wrap or float', () => {
    assert.deepEqual(rulesOf('.a { flex-wrap: wrap } .b { flex-wrap: wrap-reverse } .c { float: left }'),
      ['grid-first', 'grid-first', 'grid-first']);
    assert.deepEqual(rulesOf('.a { display: flex; flex-wrap: nowrap } .b { float: none } .c { display: grid }'), []);
  });

  it('grid-first: requires the declared layout selectors to be grids', () => {
    const css = `.app { display: grid } .lista { display: inline-grid }
      @media (width < 640px) { .app { display: none } }
      .grade { display: flex } .grade { display: grid } .menu { gap: 1rem }`;
    assert.deepEqual(auditCss(css, { layoutSelectors: ['.app', '.lista', '.grade', '.menu'] }), [
      { rule: 'grid-first', message: '".grade" troca display: grid por display: flex' },
      { rule: 'grid-first', message: '".menu" é um layout de página/grade e precisa de display: grid' },
    ]);
    assert.deepEqual(checkGridLayouts(parseCss(css), []), []);
  });

  it('motion: allows transitions, animations and smooth scrolling only when motion is allowed', () => {
    assert.deepEqual(rulesOf('.a { transition: color 1s } .b { animation: x 1s } .c { scroll-behavior: smooth }'),
      ['motion', 'motion', 'motion']);
    assert.deepEqual(rulesOf(`.c { scroll-behavior: auto }
      @media (prefers-reduced-motion: no-preference) { .a { transition: color 1s } .c { scroll-behavior: smooth } }`), []);
  });
});
