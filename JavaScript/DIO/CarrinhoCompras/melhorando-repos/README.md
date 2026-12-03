# Carrinho de Compras — `melhorando-repos`

Evolução da [primeira entrega](../DesafioCarrinho/), agora interativa. O usuário digita comandos e o carrinho é recalculado a cada passo.

```mermaid
flowchart LR
    Bin["bin/carrinho.js<br/>readline"] --> Terminal["terminal.js<br/>comando → carrinho novo"]
    Terminal --> Carrinho["carrinho.js<br/>operações puras e imutáveis"]
    Terminal --> Catalogo["catalogo.js<br/>preço e estoque"]
    Carrinho --> Dinheiro["dinheiro.js<br/>centavos ↔ R$"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioCarrinho/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Roteiro fixo no `index.js` | Menu interativo: `catalogo`, `add <código> [qtd]`, `rm <código> [qtd]`, `qtd <código> <n>`, `del <código>`, `ver`, `ajuda`, `sair` |
| Preço em `number`, onde `0.1 + 0.2` erra | Centavos inteiros; `"199,90"` ou `"199.90"` na entrada e `R$ 1.234,56` na saída |
| Qualquer quantidade é aceita | Catálogo com estoque; a quantidade vai de 1 ao disponível e `qtd X 0` tira o item |
| O array do carrinho é mutado em cada operação | Cada operação devolve um carrinho novo e congelado; um erro no meio não estraga o anterior |
| Só o total | Subtotal, unidades, frete (R$ 19,90, grátis a partir de R$ 199,00) e total |
| Erro vira `console.log` solto | `CarrinhoErro` com o motivo (`✖ Estoque insuficiente de Fone sem fio: há 5 unidade(s)`) e o menu continua |
| Sem testes | 12 testes `node:test` com 100% de linhas, branches e funções |

## Como usar

```powershell
npm test
npm start
```

```text
> add fone
✔ Fone sem fio no carrinho.
> add caneca 3
✔ Caneca térmica no carrinho.
> rm caneca
✔ Unidade(s) removida(s).
> ver
1. Fone sem fio — R$ 199,90 × 1 = R$ 199,90
2. Caneca térmica — R$ 79,00 × 2 = R$ 158,00
Itens: 3 unidade(s)
Subtotal: R$ 357,90
Frete: grátis
🎁 Total: R$ 357,90
```
