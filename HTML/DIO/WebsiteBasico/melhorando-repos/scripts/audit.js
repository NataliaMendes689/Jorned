import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import {
  COURSE_TAGS, RESEARCHED_TAGS, auditDocument, collectTagNames, findMissingTags,
} from '../src/htmlAudit.js';

/**
 * Both pages of the challenge. Only strict pages fail the run: the first delivery
 * stays faithful to the challenge, so its findings are reported as information.
 */
const PAGES = Object.freeze([
  {
    label: 'Primeira entrega (DesafioWebsite)',
    url: new URL('../../DesafioWebsite/index.html', import.meta.url),
    required: [...COURSE_TAGS, ...RESEARCHED_TAGS],
    options: { allowDeprecated: true },
    strict: false,
  },
  {
    label: 'Versão avançada (melhorando-repos/site)',
    url: new URL('../site/index.html', import.meta.url),
    required: [...COURSE_TAGS, ...RESEARCHED_TAGS.filter((tag) => tag !== 'font')],
    options: {},
    strict: true,
  },
]);

let failed = false;
for (const page of PAGES) {
  const html = await readFile(page.url, 'utf8');
  const missing = findMissingTags(html, page.required);
  const issues = auditDocument(html, page.options);

  console.log(`\n${page.label}`);
  console.log(`  arquivo: ${fileURLToPath(page.url)}`);
  console.log(`  tags distintas: ${collectTagNames(html).size}`);
  console.log(`  tags exigidas ausentes: ${missing.length ? missing.join(', ') : 'nenhuma'}`);
  console.log(`  problemas${page.strict ? '' : ' (informativo)'}: ${issues.length ? issues.length : 'nenhum'}`);
  for (const issue of issues) console.log(`    [${issue.rule}] ${issue.message}`);

  failed ||= missing.length > 0 || (page.strict && issues.length > 0);
}

process.exitCode = failed ? 1 : 0;
