/**
 * Zero-dependency CSS auditor for the streaming landing and sign-in pages.
 *
 * The parser turns a stylesheet into flat rules, each carrying the chain of
 * at-rule preludes (`@media ...`, `@container ...`) that wraps it. Every audit
 * rule is a pure function of that list, so it can be tested on small snippets.
 */

/** Widest fixed width that still fits the smallest supported viewport (320px). */
export const MAX_FIXED_WIDTH_PX = 320;

const COLOR_LITERAL = /#[0-9a-f]{3,8}\b|\b(?:rgba?|hsla?|hwb|oklch|oklab)\(/i;
const MOTION_SAFE = /prefers-reduced-motion:\s*no-preference/;
const PX_LENGTH = /\dpx\b/;
const KEYFRAMES = /@keyframes\s+([\w-]+)/g;
const ANIMATION_KEYWORDS = new Set(['none', 'infinite', 'normal', 'reverse', 'alternate', 'alternate-reverse', 'forwards',
  'backwards', 'both', 'running', 'paused', 'linear', 'ease', 'ease-in', 'ease-out', 'ease-in-out', 'step-start', 'step-end']);

/**
 * Parses CSS into rules with their declarations and enclosing at-rules.
 * Comments are removed first; at-rules without a block (such as `@import`) are skipped.
 * @param {string} css
 * @returns {{selector: string, declarations: {property: string, value: string}[], context: string[]}[]}
 */
export function parseCss(css) {
  const source = css.replace(/\/\*[\s\S]*?\*\//g, '');
  const rules = [];
  const stack = [];
  let buffer = '';
  for (const char of source) {
    if (char === '{') {
      const prelude = buffer.trim().replace(/\s+/g, ' ');
      buffer = '';
      if (prelude.startsWith('@')) {
        stack.push({ atRule: prelude });
      } else {
        const rule = { selector: prelude, declarations: [], context: stack.filter((s) => s.atRule).map((s) => s.atRule) };
        rules.push(rule);
        stack.push({ rule });
      }
    } else if (char === '}') {
      const frame = stack.pop();
      if (frame?.rule) frame.rule.declarations = parseDeclarations(buffer);
      buffer = '';
    } else if (char === ';' && !stack.at(-1)?.rule) {
      buffer = '';
    } else {
      buffer += char;
    }
  }
  return rules;
}

function parseDeclarations(body) {
  return body.split(';').map((part) => part.trim()).filter((part) => part.includes(':')).map((part) => {
    const colon = part.indexOf(':');
    return { property: part.slice(0, colon).trim().toLowerCase(), value: part.slice(colon + 1).trim() };
  });
}

/**
 * Custom properties declared on `:root` outside any at-rule (light theme), and the dark theme:
 * the light tokens overridden by `:root` inside `@media (prefers-color-scheme: dark)`.
 * @param {string} css
 * @returns {{light: Record<string, string>, dark: Record<string, string>}} token name (without `--`) to value.
 */
export function readThemeTokens(css) {
  const themes = { light: {}, dark: {} };
  for (const rule of parseCss(css)) {
    const target = themes[themeOf(rule)];
    for (const { property, value } of target ? rule.declarations : []) {
      if (property.startsWith('--')) target[property.slice(2)] = value;
    }
  }
  return { light: themes.light, dark: { ...themes.light, ...themes.dark } };
}

/** Theme a `:root` rule belongs to: top level is light, a lone dark color-scheme query is dark. */
function themeOf(rule) {
  if (rule.selector !== ':root') return null;
  if (rule.context.length === 0) return 'light';
  return rule.context.length === 1 && /prefers-color-scheme:\s*dark/.test(rule.context[0]) ? 'dark' : null;
}

/** Every value of a property across the rules whose selector list contains `selector`, in source order. */
export function valuesFor(rules, selector, property) {
  return rules
    .filter((rule) => rule.selector.split(',').map((s) => s.trim()).includes(selector))
    .flatMap((rule) => rule.declarations.filter((d) => d.property === property).map((d) => d.value));
}

const valueOf = (rule, property) => rule.declarations.find((d) => d.property === property)?.value;
const insideAt = (rule, pattern) => rule.context.some((prelude) => pattern.test(prelude));

/** Each check receives one rule and returns a message, or null when the rule is fine. */
const CHECKS = Object.freeze({
  'fixed-width': (rule) => {
    const width = valueOf(rule, 'width') ?? valueOf(rule, 'min-width');
    const px = /^(\d+(?:\.\d+)?)px$/.exec(width ?? '');
    return px && Number(px[1]) > MAX_FIXED_WIDTH_PX
      ? `"${rule.selector}" fixa ${width}; use max-width ou min() para não estourar telas de ${MAX_FIXED_WIDTH_PX}px`
      : null;
  },
  'raw-color': (rule) => {
    if (rule.selector === ':root') return null;
    const literal = rule.declarations.find((d) => !d.property.startsWith('--') && COLOR_LITERAL.test(d.value));
    return literal ? `"${rule.selector}" usa cor literal em ${literal.property}; use uma variável de :root` : null;
  },
  'px-font-size': (rule) => {
    const size = valueOf(rule, 'font-size');
    return size && /^\d+(?:\.\d+)?px$/.test(size)
      ? `"${rule.selector}" define font-size ${size}; use rem ou clamp() para respeitar o zoom de texto`
      : null;
  },
  important: (rule) => {
    const hit = rule.declarations.find((d) => /!important$/i.test(d.value));
    return hit ? `"${rule.selector}" usa !important em ${hit.property}` : null;
  },
  'focus-outline': (rule) => {
    const outline = valueOf(rule, 'outline');
    return /:focus\b(?!-)/.test(rule.selector) && /^(none|0)$/.test(outline ?? '')
      ? `"${rule.selector}" remove o contorno de foco; estilize :focus-visible em vez disso`
      : null;
  },
  responsive: (rule) => {
    const query = rule.context.find((prelude) => /^@(media|container)\b/.test(prelude) && PX_LENGTH.test(prelude));
    if (query) return `"${rule.selector}" está em "${query}"; use breakpoints em em/rem para acompanhar o zoom de texto`;
    const size = valueOf(rule, 'font-size') ?? '';
    return /\d(?:vw|vi|cqi)\b/.test(size) && !/^clamp\(/.test(size)
      ? `"${rule.selector}" define font-size ${size} só com unidade de viewport; limite com clamp() para o zoom funcionar`
      : null;
  },
  motion: (rule) => {
    if (insideAt(rule, MOTION_SAFE)) return null;
    const hit = rule.declarations.find((d) => d.property === 'transition' || d.property === 'animation'
      || (d.property === 'scroll-behavior' && d.value === 'smooth'));
    return hit ? `"${rule.selector}" usa ${hit.property} fora de @media (prefers-reduced-motion: no-preference)` : null;
  },
  'hover-focus': (rule) => {
    const parts = rule.selector.split(',').map((s) => s.trim());
    const missing = parts.find((part) => part.includes(':hover')
      && !parts.includes(part.replaceAll(':hover', ':focus-visible')) && !parts.includes(part.replaceAll(':hover', ':focus-within')));
    return missing ? `"${missing}" muda no :hover sem o mesmo estado em :focus-visible ou :focus-within para o teclado` : null;
  },
});

/**
 * Animation names referenced by `animation` and `animation-name`: the first token of each
 * comma-separated layer that is not a time, number, timing function or keyword.
 */
export function animationNames(rules) {
  return rules.flatMap((rule) => rule.declarations)
    .filter((d) => d.property === 'animation' || d.property === 'animation-name')
    .flatMap((d) => d.value.split(/,(?![^(]*\))/).map((layer) => layer.replace(/[\w-]+\([^)]*\)/g, ' ').trim().split(/\s+/)
      .find((token) => !ANIMATION_KEYWORDS.has(token) && !/^[\d.]+(m?s)?$/.test(token))))
    .filter(Boolean);
}

/** Whole-stylesheet checks: every animation points to a @keyframes and every @keyframes is used. */
function keyframesIssues(css, rules) {
  const defined = new Set([...css.replace(/\/\*[\s\S]*?\*\//g, '').matchAll(KEYFRAMES)].map(([, name]) => name));
  const used = new Set(animationNames(rules));
  return [
    ...[...used].filter((name) => !defined.has(name)).map((name) => `animation usa "${name}", mas não existe @keyframes ${name}`),
    ...[...defined].filter((name) => !used.has(name)).map((name) => `@keyframes ${name} nunca é usado por uma animation`),
  ];
}

/** Names of every audit rule, in report order. */
export const RULES = Object.freeze([...Object.keys(CHECKS), 'keyframes']);

/**
 * Runs every audit rule against a stylesheet.
 * @param {string} css
 * @returns {{rule: string, message: string}[]}
 */
export function auditCss(css) {
  const rules = parseCss(css);
  const perRule = Object.keys(CHECKS).flatMap((name) => rules.map((rule) => CHECKS[name](rule)).filter(Boolean).map((message) => ({ rule: name, message })));
  return [...perRule, ...keyframesIssues(css, rules).map((message) => ({ rule: 'keyframes', message }))];
}
