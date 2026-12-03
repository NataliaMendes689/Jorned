import { readFile } from 'node:fs/promises';
import { auditCss } from '../src/cssAudit.js';
import { checkLandingPage } from '../src/htmlChecks.js';

/**
 * Audits both deliveries. Only the improved site fails the run: the first delivery
 * stays faithful to the challenge template, so its findings are informational.
 */
const DELIVERIES = Object.freeze([
  {
    label: 'Primeira entrega (DesafioLandingPage)',
    base: new URL('../../DesafioLandingPage/', import.meta.url),
    pages: ['index.html'],
    styles: ['assets/css/reset.css', 'assets/css/styles.css'],
    strict: false,
  },
  {
    label: 'Versão avançada (melhorando-repos/site)',
    base: new URL('../site/', import.meta.url),
    pages: ['index.html', 'obrigado.html'],
    styles: ['styles.css'],
    strict: true,
  },
]);

let failed = false;
for (const delivery of DELIVERIES) {
  console.log(`\n${delivery.label}`);
  const report = async (file, check) => {
    const issues = check(await readFile(new URL(file, delivery.base), 'utf8'));
    console.log(`  ${file}: ${issues.length ? `${issues.length} problema(s)${delivery.strict ? '' : ' (informativo)'}` : 'ok'}`);
    issues.forEach((issue) => console.log(`    ${issue.rule ? `[${issue.rule}] ${issue.message}` : issue}`));
    failed ||= delivery.strict && issues.length > 0;
  };
  for (const page of delivery.pages) await report(page, checkLandingPage);
  for (const sheet of delivery.styles) await report(sheet, auditCss);
}

process.exitCode = failed ? 1 : 0;
