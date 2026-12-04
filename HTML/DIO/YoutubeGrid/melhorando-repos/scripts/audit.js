import { readFile } from 'node:fs/promises';
import { auditCss } from '../src/cssAudit.js';
import { checkLandmarks, checkPage } from '../src/htmlChecks.js';
import { LAYOUT_SELECTORS } from '../src/layouts.js';

/**
 * Audits both deliveries. Only the improved site fails the run: the first delivery
 * stays faithful to the challenge, so its findings are informational.
 */
const DELIVERIES = Object.freeze([
  {
    label: 'Primeira entrega (DesafioYoutubeGrid)',
    base: new URL('../../DesafioYoutubeGrid/', import.meta.url),
    page: 'index.html',
    styles: ['assets/css/reset.css', 'assets/css/style.css'],
    layoutSelectors: { 'assets/css/style.css': LAYOUT_SELECTORS.primeira },
    strict: false,
  },
  {
    label: 'Versão avançada (melhorando-repos/site)',
    base: new URL('../site/', import.meta.url),
    page: 'index.html',
    styles: ['styles.css'],
    layoutSelectors: { 'styles.css': LAYOUT_SELECTORS.avancada },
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
  await report(delivery.page, (html) => [...checkPage(html), ...checkLandmarks(html)]);
  for (const sheet of delivery.styles) {
    await report(sheet, (css) => auditCss(css, { layoutSelectors: delivery.layoutSelectors[sheet] ?? [] }));
  }
}

process.exitCode = failed ? 1 : 0;
