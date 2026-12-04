/**
 * Disclosure menu for narrow screens: the button toggles aria-expanded and the panel,
 * Tab and Shift+Tab stay inside the button + panel while it is open, and Escape closes it
 * and returns focus to the button. Without JavaScript the panel simply stays visible.
 */

const FOCUSABLE = 'a[href], button:not([disabled])';

/**
 * Element that must receive focus to keep Tab inside `items`, or null when the browser default is fine.
 * @param {object[]} items focusable elements in tab order
 * @param {object} current element that currently has focus
 * @param {boolean} backwards true for Shift+Tab
 */
export function focusTarget(items, current, backwards) {
  if (items.length === 0) return null;
  const [first, last] = [items[0], items.at(-1)];
  if (backwards && current === first) return last;
  if (!backwards && current === last) return first;
  return items.includes(current) ? null : first;
}

/**
 * Wires the disclosure behaviour; `root` is the document (keydown target and activeElement owner).
 * The trap is only active while the toggle button is visible, i.e. on narrow layouts.
 */
export function createMenu({ toggle, panel, root }) {
  const items = () => [toggle, ...panel.querySelectorAll(FOCUSABLE)];
  const isOpen = () => toggle.getAttribute('aria-expanded') === 'true';
  const setOpen = (open) => {
    toggle.setAttribute('aria-expanded', String(open));
    panel.toggleAttribute('data-aberto', open);
  };

  const onKeydown = (event) => {
    if (!isOpen() || !toggle.checkVisibility()) return;
    if (event.key === 'Escape') {
      setOpen(false);
      toggle.focus();
      return;
    }
    if (event.key !== 'Tab') return;
    const target = focusTarget(items(), root.activeElement, event.shiftKey);
    if (target) {
      event.preventDefault();
      target.focus();
    }
  };

  toggle.addEventListener('click', () => {
    setOpen(!isOpen());
    if (isOpen()) items()[1].focus();
  });
  root.addEventListener('keydown', onKeydown);
  setOpen(false);
  return { isOpen, onKeydown };
}

if (typeof document !== 'undefined') {
  document.documentElement.classList.add('js');
  createMenu({
    toggle: document.querySelector('[aria-controls="menu-painel"]'),
    panel: document.getElementById('menu-painel'),
    root: document,
  });
}
