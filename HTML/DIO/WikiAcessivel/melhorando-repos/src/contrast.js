/**
 * Reads color tokens from a stylesheet and computes WCAG contrast ratios.
 */

const DECLARATION = /--([\w-]+)\s*:\s*(#[0-9a-fA-F]{3,6})\s*;/g;

function declarations(block) {
  return Object.fromEntries([...block.matchAll(DECLARATION)].map(([, name, value]) => [name, value.toLowerCase()]));
}

function firstRootBlock(css) {
  return /:root\s*\{([^}]*)\}/.exec(css)?.[1] ?? '';
}

/**
 * Light tokens come from the first :root block; dark tokens override them
 * from the :root block inside @media (prefers-color-scheme: dark).
 * @param {string} css
 * @returns {{light: Record<string, string>, dark: Record<string, string>}}
 */
export function readThemeTokens(css) {
  const light = declarations(firstRootBlock(css));
  const media = /@media\s*\(prefers-color-scheme:\s*dark\)\s*\{([\s\S]*?\})\s*\}/.exec(css)?.[1] ?? '';
  return { light, dark: { ...light, ...declarations(firstRootBlock(media)) } };
}

function channel(value) {
  const c = value / 255;
  return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
}

/** Relative luminance of a #rgb or #rrggbb color, as defined by WCAG. */
export function luminance(hex) {
  let digits = hex.replace('#', '');
  if (digits.length === 3) digits = [...digits].map((d) => d + d).join('');
  const [r, g, b] = [0, 2, 4].map((i) => channel(parseInt(digits.slice(i, i + 2), 16)));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

/** WCAG contrast ratio between two colors, from 1 to 21. */
export function contrastRatio(a, b) {
  const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (light + 0.05) / (dark + 0.05);
}
