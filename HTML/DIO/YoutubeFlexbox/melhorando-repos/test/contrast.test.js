import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { contrastRatio, luminance } from '../src/contrast.js';

describe('contrast', () => {
  it('matches the WCAG extremes and expands short hex', () => {
    assert.equal(luminance('#fff'), 1);
    assert.equal(luminance('#000000'), 0);
    assert.equal(contrastRatio('#000', '#fff'), 21);
    assert.equal(contrastRatio('#fff', '#000'), 21);
  });

  it('computes a known mid-tone ratio', () => {
    assert.equal(contrastRatio('#767676', '#ffffff').toFixed(2), '4.54');
  });
});
