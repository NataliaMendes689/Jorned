import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { PLANS, PLAN_KEY, initLogin, initPlans, readPlan, savePlan, validateLogin } from '../site/app.js';

/** In-memory Storage; `blocked` makes every call throw like a browser with storage disabled. */
function fakeStorage(initial = {}, blocked = false) {
  const data = new Map(Object.entries(initial));
  const guard = () => { if (blocked) throw new Error('SecurityError'); };
  return { data, getItem: (k) => (guard(), data.get(k) ?? null), setItem: (k, v) => (guard(), data.set(k, String(v))) };
}

class FakeElement {
  constructor(props = {}) {
    Object.assign(this, { attrs: new Map(), listeners: {}, dataset: {}, textContent: '', hidden: true, value: '' }, props);
  }
  getAttribute(n) { return this.attrs.get(n) ?? null; }
  setAttribute(n, v) { this.attrs.set(n, v); }
  addEventListener(type, fn) { this.listeners[type] = fn; }
  focus() { this.focused = true; }
}

function fakeDocument(elements, buttons = []) {
  return { getElementById: (id) => elements[id] ?? null, querySelectorAll: () => buttons };
}

describe('plan storage', () => {
  it('reads only known plan ids', () => {
    assert.equal(readPlan(fakeStorage({ [PLAN_KEY]: 'multitelas' })), 'multitelas');
    assert.equal(readPlan(fakeStorage({ [PLAN_KEY]: 'toString' })), null);
    assert.equal(readPlan(fakeStorage()), null);
    assert.equal(readPlan(fakeStorage({}, true)), null);
  });

  it('saves known ids, reports blocked storage and rejects unknown ids', () => {
    const storage = fakeStorage();
    assert.equal(savePlan(storage, 'mobile'), true);
    assert.equal(storage.data.get(PLAN_KEY), 'mobile');
    assert.equal(savePlan(fakeStorage({}, true), 'mobile'), false);
    assert.throws(() => savePlan(storage, 'premium'), RangeError);
    assert.deepEqual(Object.keys(PLANS), ['mobile', 'multitelas']);
  });
});

describe('validateLogin', () => {
  it('accepts a valid e-mail and a password with 8+ characters', () => {
    assert.deepEqual(validateLogin({ email: '  ana@exemplo.com ', senha: '12345678' }), {});
  });

  it('explains empty, malformed and short values', () => {
    assert.deepEqual(validateLogin({ email: ' ', senha: '' }), { email: 'Informe o e-mail.', senha: 'Informe a senha.' });
    assert.deepEqual(validateLogin({ email: 'ana@exemplo', senha: '1234567' }), {
      email: 'Digite um e-mail válido, como nome@exemplo.com.',
      senha: 'A senha precisa ter pelo menos 8 caracteres.',
    });
  });
});

describe('initPlans', () => {
  const setup = (storage) => {
    const buttons = ['mobile', 'multitelas'].map((plano) => new FakeElement({ dataset: { plano } }));
    const status = new FakeElement();
    initPlans(fakeDocument({ 'plano-status': status }, buttons), storage);
    return { buttons, status };
  };
  const pressed = (buttons) => buttons.map((b) => b.getAttribute('aria-pressed'));

  it('restores the saved plan and saves a new choice', () => {
    const storage = fakeStorage({ [PLAN_KEY]: 'mobile' });
    const { buttons, status } = setup(storage);
    assert.deepEqual(pressed(buttons), ['true', 'false']);
    buttons[1].listeners.click();
    assert.deepEqual(pressed(buttons), ['false', 'true']);
    assert.equal(storage.data.get(PLAN_KEY), 'multitelas');
    assert.equal(status.textContent, 'Plano Multitelas escolhido e salvo neste navegador.');
  });

  it('still marks the choice when storage is blocked', () => {
    const { buttons, status } = setup(fakeStorage({}, true));
    assert.deepEqual(pressed(buttons), ['false', 'false']);
    buttons[0].listeners.click();
    assert.deepEqual(pressed(buttons), ['true', 'false']);
    assert.equal(status.textContent, 'Plano Mobile escolhido, mas este navegador não permitiu salvar a escolha.');
  });
});

describe('initLogin', () => {
  const setup = (storage) => {
    const els = {
      'plano-escolhido': new FakeElement(), 'email-erro': new FakeElement(), 'senha-erro': new FakeElement(),
      'login-status': new FakeElement(),
    };
    const email = new FakeElement();
    const senha = new FakeElement();
    els.login = new FakeElement({ elements: { email, senha } });
    initLogin(fakeDocument(els), storage);
    const submit = () => {
      const event = { prevented: false, preventDefault() { this.prevented = true; } };
      els.login.listeners.submit(event);
      return event;
    };
    return { els, email, senha, submit };
  };

  it('does nothing on pages without the form', () => {
    assert.doesNotThrow(() => initLogin(fakeDocument({}), fakeStorage()));
  });

  it('shows the saved plan, or keeps the note hidden', () => {
    const withPlan = setup(fakeStorage({ [PLAN_KEY]: 'multitelas' }));
    assert.equal(withPlan.els['plano-escolhido'].textContent, 'Plano escolhido: Multitelas.');
    assert.equal(withPlan.els['plano-escolhido'].hidden, false);
    assert.equal(setup(fakeStorage()).els['plano-escolhido'].hidden, true);
  });

  it('marks invalid fields, writes the messages and focuses the first invalid field', () => {
    const { els, email, senha, submit } = setup(fakeStorage());
    email.value = 'ana@exemplo.com';
    senha.value = '123';
    assert.equal(submit().prevented, true);
    assert.equal(email.getAttribute('aria-invalid'), 'false');
    assert.equal(senha.getAttribute('aria-invalid'), 'true');
    assert.equal(els['email-erro'].textContent, '');
    assert.equal(els['senha-erro'].textContent, 'A senha precisa ter pelo menos 8 caracteres.');
    assert.equal(senha.focused, true);
    assert.equal(els['login-status'].textContent, '');
  });

  it('confirms the demo sign-in when every field is valid', () => {
    const { els, email, senha, submit } = setup(fakeStorage());
    email.value = 'ana@exemplo.com';
    senha.value = '12345678';
    submit();
    assert.equal(email.focused, undefined);
    assert.equal(els['login-status'].textContent, 'Tudo certo! Este é um login de demonstração: nenhum dado foi enviado.');
  });
});
