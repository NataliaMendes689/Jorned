/**
 * Vesper page behaviour: the chosen plan is kept in localStorage and shown on the sign-in
 * page, and the demo sign-in form is validated with accessible error messages.
 * Pure functions take their dependencies (document, storage) as arguments so they run under node:test.
 */

/** localStorage key of the chosen plan. */
export const PLAN_KEY = 'vesper:plano';

/** Plan ids accepted by the page, mapped to their display names. */
export const PLANS = Object.freeze({ mobile: 'Mobile', multitelas: 'Multitelas' });

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const MIN_PASSWORD = 8;

/** Saved plan id, or null when nothing valid is stored or storage is blocked. */
export function readPlan(storage) {
  try {
    const id = storage.getItem(PLAN_KEY);
    return Object.hasOwn(PLANS, id ?? '') ? id : null;
  } catch {
    return null;
  }
}

/**
 * Stores a plan id. Unknown ids are a programming error; a blocked storage is not.
 * @returns {boolean} whether the choice was persisted.
 */
export function savePlan(storage, id) {
  if (!Object.hasOwn(PLANS, id)) throw new RangeError(`plano desconhecido: ${id}`);
  try {
    storage.setItem(PLAN_KEY, id);
    return true;
  } catch {
    return false;
  }
}

/**
 * Validates the demo sign-in fields.
 * @param {{email: string, senha: string}} values
 * @returns {{email?: string, senha?: string}} one message per invalid field.
 */
export function validateLogin({ email, senha }) {
  const errors = {};
  const address = email.trim();
  if (!address) errors.email = 'Informe o e-mail.';
  else if (!EMAIL.test(address)) errors.email = 'Digite um e-mail válido, como nome@exemplo.com.';
  if (!senha) errors.senha = 'Informe a senha.';
  else if (senha.length < MIN_PASSWORD) errors.senha = `A senha precisa ter pelo menos ${MIN_PASSWORD} caracteres.`;
  return errors;
}

/** Wires the plan buttons: aria-pressed mirrors the saved plan and a live region confirms each choice. */
export function initPlans(doc, storage) {
  const buttons = [...doc.querySelectorAll('[data-plano]')];
  const status = doc.getElementById('plano-status');
  const render = (current) => buttons.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.plano === current)));
  render(readPlan(storage));
  for (const button of buttons) {
    button.addEventListener('click', () => {
      const id = button.dataset.plano;
      const saved = savePlan(storage, id);
      render(id);
      status.textContent = saved
        ? `Plano ${PLANS[id]} escolhido e salvo neste navegador.`
        : `Plano ${PLANS[id]} escolhido, mas este navegador não permitiu salvar a escolha.`;
    });
  }
}

/** Wires the sign-in form: shows the saved plan, marks invalid fields and focuses the first one. */
export function initLogin(doc, storage) {
  const form = doc.getElementById('login');
  if (!form) return;
  const plan = readPlan(storage);
  const note = doc.getElementById('plano-escolhido');
  if (plan) {
    note.textContent = `Plano escolhido: ${PLANS[plan]}.`;
    note.hidden = false;
  }
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const fields = { email: form.elements.email, senha: form.elements.senha };
    const errors = validateLogin({ email: fields.email.value, senha: fields.senha.value });
    for (const [name, input] of Object.entries(fields)) {
      input.setAttribute('aria-invalid', String(name in errors));
      doc.getElementById(`${name}-erro`).textContent = errors[name] ?? '';
    }
    const firstInvalid = Object.keys(fields).find((name) => name in errors);
    if (firstInvalid) fields[firstInvalid].focus();
    doc.getElementById('login-status').textContent = firstInvalid
      ? ''
      : 'Tudo certo! Este é um login de demonstração: nenhum dado foi enviado.';
  });
}

if (typeof document !== 'undefined') {
  initPlans(document, globalThis.localStorage);
  initLogin(document, globalThis.localStorage);
}
