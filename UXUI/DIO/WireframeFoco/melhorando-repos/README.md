# Protótipo navegável do Foco — `melhorando-repos`

Evolução da [primeira entrega](../DesafioWireframe/). O wireframe estático vira um protótipo navegável de média fidelidade. As decisões de UX passam a aparecer dentro da própria página e são verificadas por testes.

```mermaid
flowchart LR
    Wire["DesafioWireframe/wireframe.css<br/>fonte única do visual"] --> Proto["prototipo/index.html"]
    Proto --> JS["prototipo.js<br/>anotações, preços, menu"]
    Tests["test/prototipo.test.js"] --> Audit["src/htmlAudit.js"]
    Tests --> Proto
    Tests --> Wire
```

## Evoluções aplicadas

| Primeira entrega (`DesafioWireframe/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Imagens estáticas do wireframe | Protótipo navegável que reaproveita o mesmo CSS, sem duplicar estilos |
| Decisões de UX só no README | Botão "Mostrar anotações de UX" abre um painel com 10 notas numeradas, ligadas aos títulos das seções |
| Seletor mensal/anual desenhado | Seletor funcional com `aria-pressed`, que troca os preços dos planos pagos |
| Menu de âncoras | Menu que marca a seção visível com `aria-current` |
| — | Skip link e controles do protótipo em uma região rotulada |
| — | 15 testes com `node:test`: auditoria de acessibilidade do wireframe e do protótipo, seções rotuladas, placeholders com descrição, e as próprias decisões de UX (três itens por bloco, CTA consistente, botões de 48 px, um único plano destacado, links válidos, depoimentos fictícios, grade responsiva e anotações completas) |

## Como executar e testar

```powershell
# a partir da pasta WireframeFoco
python -m http.server 5190     # http://localhost:5190/melhorando-repos/prototipo/
cd melhorando-repos
npm test                       # 15 testes
```
