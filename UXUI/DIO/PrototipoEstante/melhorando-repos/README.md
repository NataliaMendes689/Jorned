# Protótipo Estante validado — `melhorando-repos`

Evolução da [primeira entrega](../DesafioPrototipo/). O protótipo ganha duas telas que todo fluxo real precisa, o feedback ao adicionar e o estado vazio, e passa a ser **verificado automaticamente**: estrutura do HTML, fluxo de navegação e contraste das cores.

![Telas novas](../images/novas-telas.png)

```mermaid
flowchart LR
    inicio["Início<br/>Grid View"] <--> lista["Coleção<br/>List View"]
    inicio --> livro["Detalhe"]
    lista --> livro
    inicio --> buscar["Buscar"]
    buscar -->|"+ Adicionar"| adicionado["Feedback<br/>Desfazer / Ver na estante"]
    adicionado -->|Desfazer| buscar
    adicionado --> lista
    buscar -->|"recente: Capitu"| vazio["Sem resultados"]
    vazio --> livro
    vazio -->|Limpar| buscar
    inicio --> metas["Metas"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioPrototipo/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| "+ Adicionar" leva direto ao livro, sem confirmação | Toast "Quincas Borba foi adicionado" com **Desfazer** e **Ver na estante** (Nielsen 1 e 3) |
| Busca só mostra o caminho feliz | Estado vazio que explica o motivo e sugere o próximo passo, abrindo o livro certo (Nielsen 9 e 10) |
| Busca sem memória | Chips de buscas recentes, que poupam digitação (Nielsen 6, reconhecer em vez de lembrar) |
| Aba ativa marcada só visualmente | `aria-current="page"` na aba ativa e `role="status"` nos avisos, anunciados por leitores de tela |
| Foco do teclado com o padrão do navegador | Foco visível em todos os elementos e respeito a `prefers-reduced-motion` |
| Fluxo conferido clicando | `fluxo.js` lê o HTML como grafo e prova que as 7 telas são alcançáveis a partir do início, sem link quebrado nem beco sem saída |
| Cores escolhidas no olho | `contraste.js` aplica a fórmula da WCAG 2.2 nos tokens do `:root` e exige AA (4,5:1) em 8 combinações de texto e fundo |
| — | Auditor de HTML: doctype, `lang`, um único `h1`, ordem dos títulos, `alt`, ids duplicados e `aria-labelledby`. Ele encontrou um `h4` logo após um `h2` na primeira entrega, já corrigido |
| — | 22 testes com `node:test`, 100% das linhas cobertas, no CI |

## Roteiro de teste de usabilidade

Um protótipo navegável existe para ser testado com pessoas. Este é o roteiro proposto para 5 participantes, com 15 minutos cada:

| # | Tarefa | Sucesso quando a pessoa | Mede |
|---|---|---|---|
| 1 | "Veja em que página você parou no livro que está lendo." | Lê o "Lendo agora" ou abre o detalhe | Visibilidade do status |
| 2 | "Mostre sua coleção em forma de lista." | Usa o seletor Grade / Lista | Descoberta do List View |
| 3 | "Adicione *Quincas Borba* à estante e depois desfaça." | Usa "+ Adicionar" e "Desfazer" | Feedback e controle |
| 4 | "Procure o livro em que aparece a Capitu." | Usa a sugestão do estado vazio | Recuperação de erro |
| 5 | "Quantos livros faltam para a meta do ano?" | Chega em Metas e responde "4" | Navegação pelas abas |

Métricas por tarefa: taxa de sucesso, tempo, número de toques fora do caminho esperado e, no fim, a escala SUS (System Usability Scale).

## Como testar

```powershell
npm test     # 22 testes: HTML, fluxo, contraste e auditor
```

Para navegar, abra [`prototipo/index.html`](prototipo/index.html) no navegador.
