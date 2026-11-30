import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import {
  COURSE_TAGS, auditDocument, collectTagNames, findMissingImageFiles, findMissingTags,
} from '../src/htmlAudit.js';

export const PAGE_FILES = Object.freeze(['index.html', 'sobre.html', 'horarios.html', 'contato.html']);

/**
 * Crawls every page of both deliveries. Only the strict delivery fails the run:
 * the first delivery stays faithful to the challenge, so its findings are informational.
 */
const DELIVERIES = Object.freeze([
  { label: 'Primeira entrega (DesafioClinica)', base: new URL('../../DesafioClinica/', import.meta.url), strict: false },
  { label: 'Versão avançada (melhorando-repos/site)', base: new URL('../site/', import.meta.url), strict: true },
]);

let failed = false;
for (const delivery of DELIVERIES) {
  console.log(`\n${delivery.label}`);
  const used = new Set();
  for (const file of PAGE_FILES) {
    const url = new URL(file, delivery.base);
    const html = await readFile(url, 'utf8');
    collectTagNames(html).forEach((tag) => used.add(tag));
    const issues = [
      ...auditDocument(html, { allowDeprecated: !delivery.strict, currentPage: delivery.strict ? file : undefined }),
      ...findMissingImageFiles(html, fileURLToPath(url)),
    ];
    console.log(`  ${file}: ${issues.length ? `${issues.length} problema(s)${delivery.strict ? '' : ' (informativo)'}` : 'ok'}`);
    for (const issue of issues) console.log(`    [${issue.rule}] ${issue.message}`);
    failed ||= delivery.strict && issues.length > 0;
  }
  const missing = findMissingTags(`<${[...used].join('><')}>`, COURSE_TAGS);
  console.log(`  tags exigidas ausentes no conjunto: ${missing.length ? missing.join(', ') : 'nenhuma'}`);
  failed ||= missing.length > 0;
}

process.exitCode = failed ? 1 : 0;
