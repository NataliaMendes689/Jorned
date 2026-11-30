import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import {
  COURSE_TAGS, auditDocument, collectImageSources, collectTagNames, findMissingImageFiles, parseTags,
} from '../src/htmlAudit.js';

const FILES = ['index.html', 'sobre.html', 'horarios.html', 'contato.html'];
const MENU = ['Página Principal', 'Sobre a clínica', 'Horário de Atendimento', 'Contato'];

const load = async (base) => Object.fromEntries(await Promise.all(FILES.map(async (file) => {
  const url = new URL(file, base);
  return [file, { html: await readFile(url, 'utf8'), path: fileURLToPath(url) }];
})));

const between = (html, tag) => new RegExp(`<${tag}\\b[^>]*>[\\s\\S]*?</${tag}>`, 'i').exec(html)?.[0];
const cells = (html) => [...between(html, 'table').matchAll(/<(?:th|td)\b[^>]*>([^<]*)</g)].map((m) => m[1].trim());
const menuLabels = (html) =>
  [...html.matchAll(/<a href="(?:index|sobre|horarios|contato)\.html"[^>]*>([^<]+)<\/a>/g)].map((m) => m[1]).slice(0, 4);
const footerText = (html) => html.slice(html.lastIndexOf('Clínica Vida Plena</')).replace(/<[^>]+>/g, '').replace(/\s+/g, ' ');

const expectedTable = [
  'Serviços', 'Segunda a Sexta', 'Sábados', 'Feriados',
  'Clínica geral', '08h - 19h', '08h - 14h', '08h - 14h',
  'Psicologia', '08h - 19h', '08h - 14h', '08h - 14h',
  'Pediatria', '08h - 19h', '08h - 18h', '-',
  'Oftalmologia', '08h - 19h', '08h - 18h', '-',
];

for (const [label, base, strict] of [
  ['entrega avançada', new URL('../site/', import.meta.url), true],
  ['primeira entrega', new URL('../../DesafioClinica/', import.meta.url), false],
]) {
  describe(label, async () => {
    const pages = await load(base);

    it('has the four pages with a valid base structure', () => {
      for (const [file, { html }] of Object.entries(pages)) {
        const found = auditDocument(html, { allowDeprecated: !strict }).filter((i) => i.rule !== 'table-scope');
        assert.deepEqual(found, [], file);
      }
    });

    it('shows the same menu entries in the same order on every page', () => {
      for (const { html } of Object.values(pages)) assert.deepEqual(menuLabels(html), MENU);
    });

    it('uses a distinct header image on each page and the files exist', () => {
      const headers = Object.values(pages).map(({ html }) => collectImageSources(html)[0]);
      assert.equal(new Set(headers).size, 4);
      for (const { html, path } of Object.values(pages)) assert.deepEqual(findMissingImageFiles(html, path), []);
    });

    it('repeats the same footer contact info everywhere', () => {
      const footers = Object.values(pages).map(({ html }) => footerText(html));
      assert.ok(footers[0].includes('(11) 90000-0001'));
      assert.equal(new Set(footers).size, 1);
    });

    it('keeps the challenge table data exactly', () => {
      assert.deepEqual(cells(pages['horarios.html'].html), expectedTable);
    });

    it('has the contact form with the five required controls', () => {
      const html = pages['contato.html'].html;
      const tags = parseTags(html).filter((t) => !t.closing);
      const fields = tags.filter((t) => ['input', 'textarea'].includes(t.name) && !['submit', 'reset'].includes(t.attrs.type));
      assert.deepEqual(fields.map((t) => t.attrs.name), ['nome', 'email', 'assunto', 'mensagem']);
      assert.deepEqual(fields.filter((t) => t.name === 'input').map((t) => t.attrs.type), ['text', 'email', 'text']);
      assert.ok(/type="submit"/.test(html) && /type="reset"/.test(html));
      assert.ok(/>Enviar</.test(html) || /value="Enviar"/.test(html));
      assert.ok(/>Limpar</.test(html) || /value="Limpar"/.test(html));
    });

    it('embeds a titled maps iframe for the clinic address', () => {
      const frame = parseTags(pages['contato.html'].html).find((t) => t.name === 'iframe');
      assert.ok(frame.attrs.title);
      assert.match(frame.attrs.src, /^https:\/\/www\.google\.com\/maps\?q=.+&output=embed$/);
    });

    it('lists both phone numbers and the address on the contact page', () => {
      const html = pages['contato.html'].html;
      for (const text of ['(11) 90000-0000', '(11) 90000-0001', 'Rua das Acácias, 482']) assert.ok(html.includes(text), text);
    });

    it('covers every tag taught in the module across the site', () => {
      const used = new Set(Object.values(pages).flatMap(({ html }) => [...collectTagNames(html)]));
      assert.deepEqual(COURSE_TAGS.filter((t) => !used.has(t)), []);
    });
  });
}

describe('entrega avançada: acessibilidade', async () => {
  const pages = await load(new URL('../site/', import.meta.url));

  it('passes the strict audit, including nav aria-current, on every page', () => {
    for (const [file, { html, path }] of Object.entries(pages)) {
      assert.deepEqual([...auditDocument(html, { currentPage: file }), ...findMissingImageFiles(html, path)], [], file);
    }
  });

  it('has a skip link, banner, nav, main and contentinfo on every page', () => {
    for (const { html } of Object.values(pages)) {
      assert.ok(html.includes('class="skip-link" href="#conteudo"'));
      for (const tag of ['header', 'nav', 'main', 'footer']) assert.ok(new RegExp(`<${tag}\\b`).test(html), tag);
    }
  });

  it('has table caption, thead, tbody and scoped headers', () => {
    const table = between(pages['horarios.html'].html, 'table');
    for (const tag of ['<caption>', '<thead>', '<tbody>']) assert.ok(table.includes(tag));
    assert.equal((table.match(/scope="col"/g) ?? []).length, 4);
    assert.equal((table.match(/scope="row"/g) ?? []).length, 4);
  });

  it('declares autocomplete, required and minlength on form fields', () => {
    const html = pages['contato.html'].html;
    assert.ok(html.includes('autocomplete="name"') && html.includes('autocomplete="email"'));
    assert.equal((html.match(/\brequired\b/g) ?? []).length, 4);
    assert.ok(html.includes('minlength='));
  });

  it('lazy-loads the iframe and uses a demo action instead of mailto', () => {
    const html = pages['contato.html'].html;
    assert.ok(html.includes('loading="lazy"'));
    assert.ok(html.includes('<form action="#"'));
    assert.ok(!/<form[^>]*mailto:/.test(html));
  });

  it('ships a stylesheet with dark mode, reduced motion and print rules', async () => {
    const css = await readFile(new URL('../site/styles.css', import.meta.url), 'utf8');
    for (const needle of ['prefers-color-scheme: dark', 'prefers-reduced-motion: reduce', '@media print', ':focus-visible', '@media (min-width']) {
      assert.ok(css.includes(needle), needle);
    }
  });
});
