import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { toSvg, toTerminal } from '../src/render.js';

const qr = { modules: [[true, false], [false, true]] };

describe('toTerminal', () => {
  it('pairs rows into half blocks with a light quiet zone', () => {
    assert.equal(toTerminal(qr, { margin: 1 }), ['█▀██', '██▄█'].join('\n'));
  });

  it('pads an odd number of rows with a dark bottom half', () => {
    assert.equal(toTerminal({ modules: [[true]] }, { margin: 1 }), ['█▀█', '▀▀▀'].join('\n'));
    assert.equal(toTerminal({ modules: [[true]] }).split('\n').length, 3);
  });
});

describe('toSvg', () => {
  it('draws one square per dark module inside the quiet zone', () => {
    const svg = toSvg(qr, { margin: 1, scale: 10, title: 'Caneca <300 ml> & "tampa"' });
    assert.match(svg, /viewBox="0 0 4 4" width="40" height="40"/);
    assert.match(svg, /d="M1 1h1v1h-1zM2 2h1v1h-1z"/);
    assert.match(svg, /<title>Caneca &lt;300 ml&gt; &amp; &quot;tampa&quot;<\/title>/);
  });

  it('uses black on white by default', () => {
    const svg = toSvg(qr);
    assert.match(svg, /fill="#ffffff"/);
    assert.match(svg, /<path fill="#000000"/);
    assert.match(svg, /<title>QR Code<\/title>/);
  });
});
