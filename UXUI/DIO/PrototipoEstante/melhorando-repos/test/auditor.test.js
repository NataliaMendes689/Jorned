import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { DEPRECATED_TAGS, auditDocument, collectTagNames, findMissingTags } from '../src/htmlAudit.js'

describe('auditor de HTML reaproveitado', () => {
  it('reporta cada regra violada num documento quebrado', () => {
    const html = `<html><head><meta name="x"><title> </title></head><body>
      <h2>a</h2><h1>b</h1><h1>c</h1><h3>d</h3><h5>e</h5><font>f</font><abbr>g</abbr>
      <a>sem href</a><a href="https://x" target="_blank">x</a><img src="a.png">
      <p id="dup"></p><p id="dup"></p><a href="#nada">n</a><div aria-labelledby="fantasma"></div>
      <!-- <h6>comentário ignorado</h6> --><script>const t = '<h6>'</script></body></html>`
    const rules = auditDocument(html).map((issue) => issue.rule)
    assert.deepEqual(rules, [
      'doctype', 'html-lang', 'meta-charset', 'meta-viewport', 'title', 'single-h1', 'heading-order', 'heading-order',
      'deprecated-tag', 'abbr-title', 'anchor-href', 'blank-target-rel', 'img-alt', 'duplicate-id',
      'broken-fragment', 'aria-labelledby',
    ])
  })

  it('permite <font> quando allowDeprecated está ligado', () => {
    const rules = auditDocument('<font>x</font>', { allowDeprecated: true }).map((i) => i.rule)
    assert.equal(rules.includes('deprecated-tag'), false)
    assert.ok(DEPRECATED_TAGS.includes('font'))
  })

  it('coleta tags usadas e aponta as que faltam', () => {
    const html = "<p class='a' hidden data-x=1>t</p><ul><li>i</li></ul>"
    assert.deepEqual([...collectTagNames(html)], ['p', 'ul', 'li'])
    assert.deepEqual(findMissingTags(html, ['p', 'ol', 'ol']), ['ol'])
  })
})
