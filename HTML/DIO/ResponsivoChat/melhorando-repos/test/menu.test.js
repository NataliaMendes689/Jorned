import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import { createMenu, focusTarget } from '../site/menu.js';

/** Minimal stand-ins for the DOM objects the menu touches. */
class FakeElement {
  constructor(name, root) {
    this.name = name;
    this.root = root;
    this.attrs = new Map();
    this.listeners = {};
    this.visible = true;
  }
  getAttribute(name) { return this.attrs.get(name) ?? null; }
  setAttribute(name, value) { this.attrs.set(name, value); }
  toggleAttribute(name, force) { if (force) this.attrs.set(name, ''); else this.attrs.delete(name); }
  hasAttribute(name) { return this.attrs.has(name); }
  addEventListener(type, fn) { this.listeners[type] = fn; }
  checkVisibility() { return this.visible; }
  focus() { this.root.activeElement = this; }
}

const key = (k, shiftKey = false) => ({ key: k, shiftKey, prevented: false, preventDefault() { this.prevented = true; } });

describe('focusTarget', () => {
  const [a, b, c, outside] = ['a', 'b', 'c', 'x'];

  it('wraps from the last item to the first and back', () => {
    assert.equal(focusTarget([a, b, c], c, false), a);
    assert.equal(focusTarget([a, b, c], a, true), c);
  });

  it('lets the browser move focus inside the list and pulls stray focus back in', () => {
    assert.equal(focusTarget([a, b, c], b, false), null);
    assert.equal(focusTarget([a, b, c], b, true), null);
    assert.equal(focusTarget([a, b, c], outside, false), a);
    assert.equal(focusTarget([], a, false), null);
  });
});

describe('createMenu', () => {
  let root, toggle, panel, links, menu;

  beforeEach(() => {
    root = { activeElement: null, listeners: {}, addEventListener(type, fn) { this.listeners[type] = fn; } };
    toggle = new FakeElement('button', root);
    panel = new FakeElement('div', root);
    links = ['Baixar', 'Blog', 'Entrar'].map((n) => new FakeElement(n, root));
    panel.querySelectorAll = (selector) => {
      assert.equal(selector, 'a[href], button:not([disabled])');
      return links;
    };
    menu = createMenu({ toggle, panel, root });
  });

  it('starts closed and toggles aria-expanded and the panel on click, focusing the first link', () => {
    assert.equal(toggle.getAttribute('aria-expanded'), 'false');
    assert.equal(panel.hasAttribute('data-aberto'), false);
    toggle.listeners.click();
    assert.equal(menu.isOpen(), true);
    assert.equal(panel.hasAttribute('data-aberto'), true);
    assert.equal(root.activeElement, links[0]);
    toggle.listeners.click();
    assert.equal(menu.isOpen(), false);
    assert.equal(panel.hasAttribute('data-aberto'), false);
  });

  it('traps Tab and Shift+Tab inside the button and the panel while open', () => {
    toggle.listeners.click();
    links[2].focus();
    const forward = key('Tab');
    root.listeners.keydown(forward);
    assert.equal(forward.prevented, true);
    assert.equal(root.activeElement, toggle);
    const backward = key('Tab', true);
    root.listeners.keydown(backward);
    assert.equal(root.activeElement, links[2]);
    links[0].focus();
    const inside = key('Tab');
    root.listeners.keydown(inside);
    assert.equal(inside.prevented, false);
    assert.equal(root.activeElement, links[0]);
  });

  it('closes on Escape and returns focus to the button', () => {
    toggle.listeners.click();
    root.listeners.keydown(key('Escape'));
    assert.equal(menu.isOpen(), false);
    assert.equal(root.activeElement, toggle);
  });

  it('ignores keys while closed, other keys, and the wide layout where the button is hidden', () => {
    const closed = key('Escape');
    root.listeners.keydown(closed);
    assert.equal(root.activeElement, null);
    toggle.listeners.click();
    root.listeners.keydown(key('Enter'));
    assert.equal(menu.isOpen(), true);
    toggle.visible = false;
    links[2].focus();
    const wide = key('Tab');
    root.listeners.keydown(wide);
    assert.equal(wide.prevented, false);
    root.listeners.keydown(key('Escape'));
    assert.equal(menu.isOpen(), true);
  });
});
