import { describe, it } from 'node:test';
import assert from 'node:assert/strict';

/** Runs in its own process (node --test isolates files), so app.js is evaluated here with a fake document. */
describe('auto-init in the browser', () => {
  it('wires the plan buttons and the sign-in form of the current page', async () => {
    const button = { dataset: { plano: 'mobile' }, attrs: {}, setAttribute(n, v) { this.attrs[n] = v; }, addEventListener() {} };
    let formWired = false;
    const form = { addEventListener: () => { formWired = true; } };
    globalThis.document = {
      querySelectorAll: () => [button],
      getElementById: (id) => ({ login: form, 'plano-status': {}, 'plano-escolhido': {} })[id] ?? null,
    };
    try {
      await import('../site/app.js');
    } finally {
      delete globalThis.document;
    }
    assert.equal(button.attrs['aria-pressed'], 'false');
    assert.equal(formWired, true);
  });
});
