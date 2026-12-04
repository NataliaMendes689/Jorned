import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { MAX_FIXED_WIDTH_PX, RULES, animationNames, auditCss, parseCss, readThemeTokens, valuesFor } from '../src/cssAudit.js';

const rulesOf = (css) => auditCss(css).map((issue) => issue.rule);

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
    assert.deepEqual(RULES, ['fixed-width', 'raw-color', 'px-font-size', 'important', 'focus-outline', 'responsive', 'motion', 'hover-focus', 'keyframes']);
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
    assert.deepEqual(rulesOf('a:focus-visible { outline: none } a:focus { top: 0 } a:hover, a:focus-visible { outline: none }'), []);
  });

  it('responsive: requires em/rem breakpoints in media and container queries', () => {
    assert.deepEqual(auditCss('@media (min-width: 768px) { @supports (gap: 1rem) { .a { top: 0 } } }'), [
      { rule: 'responsive', message: '".a" está em "@media (min-width: 768px)"; use breakpoints em em/rem para acompanhar o zoom de texto' },
    ]);
    assert.deepEqual(rulesOf('@container card (width > 30px) { .a { top: 0 } }'), ['responsive']);
    assert.deepEqual(rulesOf(`@media (width >= 48em) { .a { top: 0 } } @container (width >= 30rem) { .b { top: 0 } }
      @supports (width: 1px) { .c { top: 0 } }`), []);
  });

  it('responsive: rejects font sizes made only of viewport units, but allows them inside clamp()', () => {
    assert.deepEqual(rulesOf('.a { font-size: 4vw } .b { font-size: calc(1rem + 2vi) } .c { font-size: 3cqi }'),
      ['responsive', 'responsive', 'responsive']);
    assert.deepEqual(rulesOf('.a { font-size: clamp(1rem, 1rem + 2vw, 3rem) } .b { font-size: 1.5rem } .c { width: 50vw }'), []);
  });

  it('motion: allows transitions, animations and smooth scrolling only when motion is allowed', () => {
    assert.deepEqual(rulesOf('.a { transition: color 1s } .b { animation: x 1s } .c { scroll-behavior: smooth } @keyframes x { to { top: 0 } }'),
      ['motion', 'motion', 'motion']);
    assert.deepEqual(rulesOf(`.c { scroll-behavior: auto }
      @media (prefers-reduced-motion: no-preference) { .a { transition: color 1s } .c { scroll-behavior: smooth } }`), []);
  });

  it('hover-focus: requires a keyboard twin (:focus-visible or :focus-within) for every :hover selector', () => {
    assert.deepEqual(auditCss('.a:hover, .b { top: 0 }'), [
      { rule: 'hover-focus', message: '".a:hover" muda no :hover sem o mesmo estado em :focus-visible ou :focus-within para o teclado' },
    ]);
    assert.deepEqual(rulesOf(`.a:hover, .a:focus-visible { top: 0 }
      .l:has(.c:hover) .d, .l:has(.c:focus-within) .d { top: 0 } .x { top: 0 }`), []);
  });

  it('keyframes: flags animations without @keyframes and @keyframes nobody uses', () => {
    assert.deepEqual(auditCss(`@media (prefers-reduced-motion: no-preference) { .a { animation: brilho 2s ease infinite } }
      /* @keyframes comentado {} */ @keyframes sobra { to { top: 0 } }`), [
      { rule: 'keyframes', message: 'animation usa "brilho", mas não existe @keyframes brilho' },
      { rule: 'keyframes', message: '@keyframes sobra nunca é usado por uma animation' },
    ]);
  });
});

describe('animationNames', () => {
  it('skips times, numbers, keywords and timing functions in every layer', () => {
    const rules = parseCss(`.a { animation: 1s cubic-bezier(.1, .2, .3, 1) 2 alternate gira, .5s linear infinite pulsa }
      .b { animation-name: brilha } .c { animation: none } .d { color: red }`);
    assert.deepEqual(animationNames(rules), ['gira', 'pulsa', 'brilha']);
  });
});
