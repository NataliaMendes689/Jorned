import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { MAX_FIXED_WIDTH_PX, RULES, auditCss, parseCss, readTokens } from '../src/cssAudit.js';

const rulesOf = (css) => auditCss(css).map((issue) => issue.rule);

describe('parseCss', () => {
  it('keeps selectors, declarations and the enclosing at-rules', () => {
    const rules = parseCss(`
      @import url("reset.css");
      /* comentário { ignorado } */
      a { color: red; }
      @media (width < 40rem) { @supports (display: grid) { .x { display: grid; gap: 1rem } } }
    `);
    assert.deepEqual(rules, [
      { selector: 'a', declarations: [{ property: 'color', value: 'red' }], context: [] },
      {
        selector: '.x',
        declarations: [{ property: 'display', value: 'grid' }, { property: 'gap', value: '1rem' }],
        context: ['@media (width < 40rem)', '@supports (display: grid)'],
      },
    ]);
  });

  it('tolerates a stray closing brace', () => {
    assert.deepEqual(parseCss('} b { top: 0 }'), [{ selector: 'b', declarations: [{ property: 'top', value: '0' }], context: [] }]);
  });
});

describe('readTokens', () => {
  it('reads only custom properties of the top-level :root', () => {
    const css = ':root { --a: #fff; color: red } @media print { :root { --a: #000 } } .x { --b: 1 }';
    assert.deepEqual(readTokens(css), { a: '#fff' });
  });
});

describe('auditCss', () => {
  it('exposes every rule name', () => {
    assert.deepEqual(RULES, ['fixed-width', 'raw-color', 'px-font-size', 'important', 'gradient-text', 'focus-outline', 'fixed-background']);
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

  it('requires the -webkit- prefix and an @supports guard for transparent gradient text', () => {
    assert.deepEqual(rulesOf('.a { background-clip: text }'), ['gradient-text']);
    assert.deepEqual(rulesOf('.a { -webkit-background-clip: text; background-clip: text; color: transparent }'), ['gradient-text']);
    assert.deepEqual(rulesOf('.a { -webkit-background-clip: text; background-clip: text; color: var(--x) }'), []);
    assert.deepEqual(rulesOf(`@supports (background-clip: text) {
      .a { -webkit-background-clip: text; background-clip: text; color: transparent } }`), []);
  });

  it('rejects removing the focus outline but allows :focus-visible styling', () => {
    assert.deepEqual(rulesOf('a:focus { outline: none } b:focus { outline: 0 }'), ['focus-outline', 'focus-outline']);
    assert.deepEqual(rulesOf('a:focus-visible { outline: none } a:focus { top: 0 } a:hover { outline: none }'), []);
  });

  it('allows fixed backgrounds only when motion is allowed', () => {
    assert.deepEqual(rulesOf('.a { background-attachment: fixed }'), ['fixed-background']);
    assert.deepEqual(rulesOf('@media (prefers-reduced-motion: no-preference) { .a { background-attachment: fixed } }'), []);
  });
});
