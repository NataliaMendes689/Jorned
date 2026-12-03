import { randomInt as cryptoRandomInt } from 'node:crypto';

/**
 * Password generator for store accounts. Uses a cryptographically secure source,
 * guarantees one character of each selected class and validates the configuration.
 */

export const CLASSES = Object.freeze({
  upper: 'ABCDEFGHJKLMNPQRSTUVWXYZ',
  lower: 'abcdefghijkmnopqrstuvwxyz',
  numbers: '23456789',
  symbols: '!@#$%^&*()-_=+',
});

export const MIN_LENGTH = 8;
export const MAX_LENGTH = 128;

const ENV_KEYS = Object.freeze({
  upper: 'UPPERCASE_LETTERS', lower: 'LOWERCASE_LETTERS', numbers: 'NUMBERS', symbols: 'SPECIAL_CHARACTERS',
});

/**
 * Reads the same variables as the first delivery, strictly: flags must be "true" or "false"
 * and the length must be an integer. Missing values fall back to safe defaults.
 * @param {Record<string, string | undefined>} env
 */
export function readPasswordConfig(env) {
  const config = { length: 16 };
  for (const [key, variable] of Object.entries(ENV_KEYS)) {
    const value = env[variable] ?? 'true';
    if (value !== 'true' && value !== 'false') throw new TypeError(`${variable} deve ser true ou false (recebido "${value}")`);
    config[key] = value === 'true';
  }
  if (env.PASSWORD_LENGTH !== undefined) {
    if (!/^\d+$/.test(env.PASSWORD_LENGTH)) throw new TypeError(`PASSWORD_LENGTH deve ser um inteiro (recebido "${env.PASSWORD_LENGTH}")`);
    config.length = Number(env.PASSWORD_LENGTH);
  }
  return config;
}

function selectedPools({ length, ...flags }) {
  if (!Number.isInteger(length) || length < MIN_LENGTH || length > MAX_LENGTH) {
    throw new RangeError(`o tamanho deve ficar entre ${MIN_LENGTH} e ${MAX_LENGTH} (recebido ${length})`);
  }
  const pools = Object.keys(CLASSES).filter((key) => flags[key]).map((key) => CLASSES[key]);
  if (pools.length === 0) throw new RangeError('selecione ao menos um tipo de caractere');
  return pools;
}

/**
 * Generates a password. Ambiguous characters (0/O, 1/l/I) are left out of the pools.
 * @param {{length: number, upper?: boolean, lower?: boolean, numbers?: boolean, symbols?: boolean}} config
 * @param {(max: number) => number} [randomInt] injectable for deterministic tests.
 */
export function generatePassword(config, randomInt = cryptoRandomInt) {
  const pools = selectedPools(config);
  const all = pools.join('');
  const pick = (pool) => pool[randomInt(pool.length)];
  const chars = [...pools.map(pick), ...Array.from({ length: config.length - pools.length }, () => pick(all))];
  for (let i = chars.length - 1; i > 0; i--) {
    const j = randomInt(i + 1);
    [chars[i], chars[j]] = [chars[j], chars[i]];
  }
  return chars.join('');
}

/** Approximate entropy in bits (length × log2 of the pool size). */
export function entropyBits(config) {
  return config.length * Math.log2(selectedPools(config).join('').length);
}

/** Qualitative label for an entropy value. */
export const strength = (bits) => (bits >= 100 ? 'muito forte' : bits >= 75 ? 'forte' : bits >= 50 ? 'razoável' : 'fraca');
