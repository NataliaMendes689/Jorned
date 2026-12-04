import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { readFile } from 'node:fs/promises';
import { auditCss, parseCss, readThemeTokens, valuesFor } from '../src/cssAudit.js';
import { checkLandmarks, checkPage, checkViewport, startTags } from '../src/htmlChecks.js';
import { contrastRatio } from '../src/contrast.js';

const SITE = new URL('../site/', import.meta.url);
const FIRST = new URL('../../DesafioStreaming/', import.meta.url);
const read = (base, file) => readFile(new URL(file, base), 'utf8');

const index = await read(SITE, 'index.html');
const entrar = await read(SITE, 'entrar.html');
const css = await read(SITE, 'styles.css');
const rules = parseCss(css);
const tokens = readThemeTokens(css).light;
const firstIndex = await read(FIRST, 'index.html');
const firstSignIn = await read(FIRST, 'signIn.html');
const firstCss = await Promise.all(['global', 'index', 'signIn'].map((f) => read(FIRST, `assets/css/${f}.css`)));
const firstRules = parseCss(firstCss.join('\n'));

/** Text/background token pairs used by the pages and the minimum WCAG ratio each needs. */
const PAIRS = [
  ['texto', 'bg', 4.5], ['texto', 'cartao', 4.5], ['texto', 'cartao-topo', 4.5], ['texto-suave', 'bg', 4.5],
  ['texto-suave', 'campo', 4.5], ['link', 'bg', 4.5], ['destaque', 'cartao', 4.5], ['destaque', 'bg', 4.5],
  ['sobre-botao', 'botao', 4.5], ['sobre-botao', 'botao-fim', 4.5], ['sobre-botao-claro', 'botao-claro', 4.5],
  ['erro', 'bg', 4.5], ['erro', 'cartao', 4.5], ['texto', 'campo', 4.5], ['borda-campo', 'campo', 3],
  ['foco', 'bg', 3], ['foco', 'cartao', 3], ['contorno', 'bg', 3],
];

const contexts = (selector, property) => rules
  .filter((r) => r.selector.split(',').map((s) => s.trim()).includes(selector))
  .flatMap((r) => r.declarations.filter((d) => d.property === property).map((d) => [r.context.join(' '), d.value]));

describe('versão avançada', () => {
  it('passes the viewport, page, landmark and CSS audits on both pages', () => {
    for (const html of [index, entrar]) {
      assert.deepEqual(checkViewport(html), []);
      assert.deepEqual(checkPage(html), []);
      assert.deepEqual(checkLandmarks(html), []);
    }
    assert.deepEqual(auditCss(css), []);
  });

  it('keeps every token pair above its WCAG AA minimum', () => {
    assert.equal(PAIRS.length, 18);
    for (const [fg, bg, min] of PAIRS) {
      const ratio = contrastRatio(tokens[fg], tokens[bg]);
      assert.ok(ratio >= min, `${fg} sobre ${bg} = ${ratio.toFixed(2)} < ${min}`);
    }
  });

  it('keeps the expert animations, all behind prefers-reduced-motion', () => {
    const moving = rules.filter((r) => r.declarations.some((d) => ['animation', 'transition'].includes(d.property)));
    assert.equal(moving.length, 8);
    for (const rule of moving) assert.match(rule.context.join(' '), /prefers-reduced-motion: no-preference/, rule.selector);
    assert.deepEqual(contexts('.hero', 'animation'), [['@media (prefers-reduced-motion: no-preference)', 'gradiente 10s ease infinite alternate']]);
    assert.deepEqual(contexts('.hero__cta', 'animation'), [['@media (prefers-reduced-motion: no-preference)', 'balanco 2.2s linear infinite']]);
    assert.match(css, /@keyframes gradiente/);
    assert.match(css, /@keyframes balanco/);
  });

  it('mirrors every hover effect for the keyboard, including the 3D tilt of the plan cards', () => {
    assert.deepEqual(contexts('.planos:has(.plano:nth-child(1):focus-within) .plano:nth-child(2)', 'transform'), [
      ['@media (prefers-reduced-motion: no-preference) and (hover: hover) and (width >= 48em)', 'rotateY(-45deg)'],
    ]);
    assert.deepEqual(valuesFor(rules, '.universo:focus-visible .universo__capa', 'opacity'), ['0']);
    assert.deepEqual(valuesFor(rules, '.botao--gradiente:focus-visible', 'transform'), ['scale(1.05)']);
    assert.deepEqual(valuesFor(rules, ':focus-visible', 'outline'), ['3px solid var(--foco)']);
  });

  it('is mobile-first with a single em breakpoint for the two-column plans', () => {
    const queries = new Set(rules.flatMap((r) => r.context).filter((c) => c.startsWith('@media') && !/prefers-/.test(c)));
    assert.deepEqual([...queries], ['@media (width >= 48em)']);
    assert.deepEqual(contexts('.planos', 'grid-template-columns'), [['@media (width >= 48em)', 'repeat(2, minmax(0, 1fr))']]);
    assert.deepEqual(valuesFor(rules, '.universos', 'grid-template-columns'), ['repeat(auto-fill, minmax(min(100%, 16rem), 1fr))']);
  });

  it('turns the plan cards into toggle buttons with a live status', () => {
    assert.equal(index.match(/<button type="button" class="botao botao--gradiente" data-plano="(mobile|multitelas)" aria-pressed="false">/g).length, 2);
    assert.match(index, /<p class="status" id="plano-status" role="status"><\/p>/);
    for (const html of [index, entrar]) assert.match(html, /<script type="module" src="app.js"><\/script>/);
  });

  it('turns the content cards into links whose scene art is decorative', () => {
    const tags = startTags(index);
    assert.equal(tags.filter((t) => t.attrs.class === 'universo').length, 6);
    const scenes = tags.filter((t) => t.attrs.class === 'universo__cena');
    assert.equal(scenes.length, 6);
    for (const scene of scenes) assert.equal(scene.attrs.alt, '');
    assert.ok(tags.filter((t) => t.attrs.class === 'universo__capa').every((t) => t.attrs.alt.startsWith('Explorar ')));
  });

  it('labels the sign-in fields and ties each one to its error message', () => {
    const tags = startTags(entrar);
    assert.ok(tags.some((t) => t.name === 'form' && 'novalidate' in t.attrs));
    for (const [id, autocomplete] of [['email', 'email'], ['senha', 'current-password']]) {
      const input = tags.find((t) => t.attrs.id === id);
      assert.equal(input.attrs['aria-describedby'], `${id}-erro`);
      assert.equal(input.attrs.autocomplete, autocomplete);
      assert.ok('required' in input.attrs);
      assert.ok(tags.some((t) => t.attrs.id === `${id}-erro`));
    }
    assert.match(entrar, /<p class="status" id="login-status" role="status"><\/p>/);
  });

  it('offers a skip link and gives every image intrinsic size', () => {
    for (const html of [index, entrar]) {
      assert.match(html, /<a class="pular" href="#conteudo">Pular para o conteúdo<\/a>/);
      for (const img of startTags(html).filter((t) => t.name === 'img')) assert.ok(img.attrs.width && img.attrs.height, img.attrs.src);
    }
  });

  it('references only files that exist', () => {
    const refs = [index, entrar].flatMap((html) => startTags(html).flatMap((t) => [t.attrs.src, t.name === 'link' && t.attrs.href]))
      .filter(Boolean);
    refs.push(...[...css.matchAll(/url\("([^"]+)"\)/g)].map(([, ref]) => ref));
    assert.equal(refs.length, 2 * 7 + 17 + 2);
    for (const ref of refs) assert.ok(existsSync(new URL(ref, SITE)), ref);
  });
});

describe('primeira entrega', () => {
  it('has the two pages of the expert project: landing and sign-in', () => {
    for (const hook of ['class="header"', 'class="subscription"', 'class="contents container"', 'class="footer container"']) {
      assert.ok(firstIndex.includes(hook), hook);
    }
    assert.equal(firstIndex.match(/class="subscription__card"/g).length, 2);
    assert.equal(firstIndex.match(/class="contents__card"/g).length, 6);
    assert.match(firstSignIn, /<form class="login container">/);
  });

  it('keeps the expert animations: gradient, wiggle, 3D tilt and the art swap', () => {
    assert.deepEqual(valuesFor(firstRules, '.header', 'animation'), ['gradient 10s ease infinite alternate']);
    assert.deepEqual(valuesFor(firstRules, '.header__button', 'animation'), ['wiggle 2.2s linear infinite']);
    assert.deepEqual(valuesFor(firstRules, '.subscription__plans:has(.subscription__card:nth-child(1):hover) .subscription__card:nth-child(2)', 'transform'),
      ['rotateY(-45deg)', 'none']);
    for (let n = 1; n <= 6; n++) assert.match(valuesFor(firstRules, `.contents__card:nth-child(${n}):hover`, 'background-image')[0], /-cena\.svg/);
  });

  it('shows what the improved version fixes', () => {
    const found = new Set(firstCss.flatMap((sheet) => auditCss(sheet).map((issue) => issue.rule)));
    assert.deepEqual([...found].sort(), ['hover-focus', 'important', 'motion', 'raw-color', 'responsive']);
    assert.ok(checkPage(firstSignIn).includes('campo email sem <label for>'));
  });
});

describe('identidade própria nas duas entregas', () => {
  it('reproduces the structure without the reference brand, its colours, fonts or images', async () => {
    const files = [index, entrar, css, firstIndex, firstSignIn, ...firstCss];
    for (const svg of ['logo', 'selo-originais', 'universo-originais', 'universo-originais-cena']) files.push(await read(SITE, `img/${svg}.svg`));
    for (const text of files) {
      assert.doesNotMatch(text, /hbo|warner|(?<![\w-])max(?![\w-])|cartoon network|#ff00e5|#b535f6|#9b34ef|#020228|raleway|quicksand|\.webp|\.png/i);
    }
  });
});
