/**
 * Output formats for an encoded QR Code. Both keep a light quiet zone around the symbol,
 * which readers need to find the finder patterns.
 */

/**
 * Terminal rendering with half blocks: each text line shows two module rows.
 * Light modules are drawn as blocks so the code reads on dark terminal themes.
 * @param {{modules: boolean[][]}} qr
 * @param {{margin?: number}} [options]
 */
export function toTerminal({ modules }, { margin = 2 } = {}) {
  const size = modules.length + margin * 2;
  const light = (x, y) => {
    const [mx, my] = [x - margin, y - margin];
    return !(modules[my]?.[mx] ?? false);
  };
  const lines = [];
  for (let y = 0; y < size; y += 2) {
    let line = '';
    for (let x = 0; x < size; x++) {
      const top = light(x, y);
      const bottom = y + 1 < size ? light(x, y + 1) : false;
      line += top && bottom ? '█' : top ? '▀' : bottom ? '▄' : ' ';
    }
    lines.push(line);
  }
  return lines.join('\n');
}

const escapeXml = (text) => text.replace(/[<>&"]/g, (c) => ({ '<': '&lt;', '>': '&gt;', '&': '&amp;', '"': '&quot;' })[c]);

/**
 * Scalable SVG with one path for all dark modules and an accessible title.
 * @param {{modules: boolean[][]}} qr
 * @param {{margin?: number, scale?: number, dark?: string, light?: string, title?: string}} [options]
 */
export function toSvg({ modules }, { margin = 4, scale = 8, dark = '#000000', light = '#ffffff', title = 'QR Code' } = {}) {
  const size = modules.length + margin * 2;
  const path = modules.flatMap((row, y) => row.map((on, x) => (on ? `M${x + margin} ${y + margin}h1v1h-1z` : ''))).join('');
  return [
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${size} ${size}" width="${size * scale}" height="${size * scale}" shape-rendering="crispEdges" role="img">`,
    `<title>${escapeXml(title)}</title>`,
    `<rect width="${size}" height="${size}" fill="${light}"/>`,
    `<path fill="${dark}" d="${path}"/>`,
    '</svg>',
    '',
  ].join('\n');
}
