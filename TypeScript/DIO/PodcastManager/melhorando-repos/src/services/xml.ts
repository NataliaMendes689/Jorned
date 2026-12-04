/** Caracteres fora da faixa permitida pelo XML 1.0, removidos antes de escapar. */
const INVALID_XML_CHARS =
  // eslint-disable-next-line no-control-regex -- a faixa permitida do XML 1.0 começa em TAB, LF e CR
  /[^\u{9}\u{A}\u{D}\u{20}-\u{D7FF}\u{E000}-\u{FFFD}\u{10000}-\u{10FFFF}]/gu;

/** Escapa texto para conteúdo de elemento ou valor de atributo XML. */
export function escapeXml(value: string): string {
  return value
    .replace(INVALID_XML_CHARS, '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

/** Elemento simples com o texto já escapado. */
export function element(name: string, text: string): string {
  return `<${name}>${escapeXml(text)}</${name}>`;
}
