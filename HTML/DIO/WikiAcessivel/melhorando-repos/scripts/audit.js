import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import {
  SEMANTIC_TAGS, auditDocument, collectTagNames, findMissingImageFiles, findMissingStylesheets, findMissingTags,
} from '../src/htmlAudit.js';

/**
 * Crawls every page of both deliveries. Only the strict delivery fails the run:
 * the first delivery stays faithful to the challenge, so its findings are informational.
 */
const DELIVERIES = Object.freeze([
  { label: 'Primeira entrega (DesafioWiki)', base: new URL('../../DesafioWiki/', import.meta.url), pages: ['index.html'], strict: false },
  { label: 'Versão avançada (melhorando-repos/site)', base: new URL('../site/', import.meta.url), pages: ['index.html', 'glossario.html'], strict: true },
]);

let failed = false;
for (const delivery of DELIVERIES) {
  console.log(`\n${delivery.label}`);
  const used = new Set();
  for (const file of delivery.pages) {
    const url = new URL(file, delivery.base);
    const path = fileURLToPath(url);
    const html = await readFile(url, 'utf8');
    collectTagNames(html).forEach((tag) => used.add(tag));
    const issues = [
      ...auditDocument(html, { currentPage: delivery.strict ? file : undefined }),
      ...findMissingImageFiles(html, path),
      ...findMissingStylesheets(html, path),
    ];
    console.log(`  ${file}: ${issues.length ? `${issues.length} problema(s)${delivery.strict ? '' : ' (informativo)'}` : 'ok'}`);
    for (const issue of issues) console.log(`    [${issue.rule}] ${issue.message}`);
    failed ||= delivery.strict && issues.length > 0;
  }
  const missing = findMissingTags(`<${[...used].join('><')}>`, SEMANTIC_TAGS);
  console.log(`  elementos semânticos ausentes: ${missing.length ? missing.join(', ') : 'nenhum'}`);
  failed ||= delivery.strict && missing.length > 0;
}

process.exitCode = failed ? 1 : 0;
