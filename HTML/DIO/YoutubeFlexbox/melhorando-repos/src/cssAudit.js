/**
 * Zero-dependency CSS auditor for the video home page.
 *
 * The parser turns a stylesheet into flat rules, each carrying the chain of
 * at-rule preludes (`@media ...`, `@supports ...`) that wraps it. Every audit
 * rule is a pure function of that list, so it can be tested on small snippets.
 */

/** Widest fixed width that still fits the smallest supported viewport (320px). */
export const MAX_FIXED_WIDTH_PX = 320;

const COLOR_LITERAL = /#[0-9a-f]{3,8}\b|\b(?:rgba?|hsla?|hwb|oklch|oklab)\(/i;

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
      const prelude = buffer.trim();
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
  const light = {};
  const dark = {};
  for (const rule of parseCss(css)) {
    if (rule.selector !== ':root') continue;
    const target = rule.context.length === 0 ? light
      : rule.context.length === 1 && /prefers-color-scheme:\s*dark/.test(rule.context[0]) ? dark : null;
    if (!target) continue;
    for (const { property, value } of rule.declarations) {
      if (property.startsWith('--')) target[property.slice(2)] = value;
    }
  }
  return { light, dark: { ...light, ...dark } };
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
  'gradient-text': (rule) => {
    if (valueOf(rule, 'background-clip') !== 'text') return null;
    if (valueOf(rule, '-webkit-background-clip') !== 'text') {
      return `"${rule.selector}" precisa de -webkit-background-clip: text junto de background-clip: text`;
    }
    return valueOf(rule, 'color') === 'transparent' && !insideAt(rule, /^@supports\b.*background-clip:\s*text/)
      ? `"${rule.selector}" deixa o texto transparente fora de @supports (background-clip: text) e some sem suporte`
      : null;
  },
  'focus-outline': (rule) => {
    const outline = valueOf(rule, 'outline');
    return /:focus\b(?!-)/.test(rule.selector) && /^(none|0)$/.test(outline ?? '')
      ? `"${rule.selector}" remove o contorno de foco; estilize :focus-visible em vez disso`
      : null;
  },
  'flexbox-only': (rule) => {
    const display = valueOf(rule, 'display');
    if (display && /^(inline-)?grid$/.test(display)) return `"${rule.selector}" usa display: ${display}; o desafio pede layout com Flexbox`;
    const float = valueOf(rule, 'float');
    return float && float !== 'none' ? `"${rule.selector}" usa float: ${float}; use Flexbox para posicionar` : null;
  },
  'fixed-background': (rule) =>
    valueOf(rule, 'background-attachment') === 'fixed' && !insideAt(rule, /prefers-reduced-motion:\s*no-preference/)
      ? `"${rule.selector}" usa background-attachment: fixed fora de @media (prefers-reduced-motion: no-preference)`
      : null,
});

/** Names of every audit rule, in report order. */
export const RULES = Object.freeze(Object.keys(CHECKS));

/**
 * Runs every audit rule against a stylesheet.
 * @param {string} css
 * @returns {{rule: string, message: string}[]}
 */
export function auditCss(css) {
  const rules = parseCss(css);
  return RULES.flatMap((name) => rules.map((rule) => CHECKS[name](rule)).filter(Boolean).map((message) => ({ rule: name, message })));
}
