import { describe, it } from 'node:test';
import assert from 'node:assert/strict';

/** Runs in its own process (node --test isolates files), so menu.js is evaluated here with a fake document. */
function fakeElement(doc) {
  const attrs = new Map();
  return {
    getAttribute: (n) => attrs.get(n) ?? null,
    setAttribute: (n, v) => attrs.set(n, v),
    toggleAttribute: (n, on) => (on ? attrs.set(n, '') : attrs.delete(n)),
    addEventListener() {},
    focus() { doc.activeElement = this; },
  };
}

describe('auto-init in the browser', () => {
  it('marks <html> with .js and wires the button found in the document', async () => {
    const classes = new Set();
    const doc = { activeElement: null, listeners: {}, addEventListener(type, fn) { this.listeners[type] = fn; } };
    const toggle = fakeElement(doc);
    const panel = fakeElement(doc);
    panel.querySelectorAll = () => [];
    Object.assign(doc, {
      documentElement: { classList: { add: (c) => classes.add(c) } },
      querySelector: (s) => (s === '[aria-controls="menu-painel"]' ? toggle : null),
      getElementById: (id) => (id === 'menu-painel' ? panel : null),
    });
    globalThis.document = doc;
    try {
      await import('../site/menu.js');
    } finally {
      delete globalThis.document;
    }
    assert.deepEqual([...classes], ['js']);
    assert.equal(toggle.getAttribute('aria-expanded'), 'false');
    assert.equal(typeof doc.listeners.keydown, 'function');
  });
});
