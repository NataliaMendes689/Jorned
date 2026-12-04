/**
 * Selectors that the `grid-first` rule requires to be grids in each delivery:
 * the page shell, the header, the content areas, the video grid and the card.
 */
export const LAYOUT_SELECTORS = Object.freeze({
  primeira: Object.freeze(['.pagina', '.cabecalho', '.videos', '.video', '.info']),
  avancada: Object.freeze(['.app', '.cabecalho', '.conteudo__grade', '.videos', '.video', '.curtos__lista', '.chips__lista', '.trilha']),
});
