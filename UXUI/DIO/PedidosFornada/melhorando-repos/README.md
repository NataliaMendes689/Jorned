# Fornada interativa — `melhorando-repos`

Evolução da [primeira entrega](../DesafioPedidos/). O protótipo deixa de simular a lógica com valores fixos e passa a **calcular de verdade**: carrinho, meio a meio, cupons, entrega grátis, pedido mínimo, checkout validado e acompanhamento do pedido. As regras vivem em módulos puros e testados, e o orçamento também vira um cálculo verificável.

![Protótipo interativo](../images/interativo.png)

```mermaid
flowchart LR
    tokens["tokens.css<br/>(primeira entrega)"] --> ui["prototipo/index.html<br/>+ app.js"]
    cardapio["cardapio.js"] --> regras["carrinho.js<br/>preço, cupom, entrega,<br/>checkout"]
    regras --> ui
    rotas["rotas.js<br/>mapa de navegação"] --> ui
    rotas --> fluxo["fluxo.js<br/>auditoria do grafo"]
    orc["dados/orcamento.json"] --> calc["orcamento.js<br/>imposto e parcelas"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioPedidos/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Preço por tamanho e borda via `:has()`, com 6 valores escritos à mão | `precoUnitario()` calcula qualquer combinação. Um teste confere que os 6 valores do protótipo CSS batem com a regra |
| Uma pizza, um sabor | **Meio a meio** na média e na grande, cobrando o sabor mais caro |
| Carrinho estático | Carrinho real: soma quantidades da mesma configuração, limita a 10 e remove a linha ao zerar |
| Campo de cupom decorativo | Cupons `BEMVINDO` (R$ 10 a partir de R$ 50) e `FORNADA10` (10% com teto de R$ 20), com mensagem de erro clara |
| "Faltam R$ 16,10 para a entrega grátis" fixo | Barra de progresso até a entrega grátis, calculada sobre o valor **depois** do desconto |
| Sem pedido mínimo | O botão fica desabilitado e avisa quanto falta para os R$ 30,00 |
| Checkout sem validação | Rua, número, CEP e pagamento validados; troco precisa ser maior que o total. Erros ficam ao lado do campo, com `aria-invalid` e foco no primeiro |
| Status do pedido fixo | Pedido criado no checkout, linha do tempo que avança e "Pedir de novo" que remonta o carrinho |
| Valores com vírgula no HTML | Tudo em **centavos inteiros**, para não acumular erro de ponto flutuante |
| Navegação por `:target` | Roteador por hash com parâmetro (`#produto/calabresa`). O mapa de rotas também é auditado como grafo |
| Orçamento de R$ 7.820,00 só com horas × valor | Orçamento com 10% de contingência e 6% de imposto **embutido no preço**, com parcelas 40/30/30 que fecham no centavo |
| — | CSP sem `'unsafe-inline'`, DOM montado com `createElement` e `textContent`, e estado salvo na sessão com `try/catch` |
| — | 38 testes com `node:test`: regras, orçamento, HTML, fluxo e contraste WCAG dos tokens |

## Orçamento revisado

| Item | Valor |
|---|---|
| Serviço (92 h × R$ 85,00) | R$ 7.820,00 |
| Contingência (10%) | R$ 782,00 |
| Impostos (6% do preço final, Simples Nacional, Anexo III, primeira faixa) | R$ 549,06 |
| **Total** | **R$ 9.151,06** |
| Parcelas (40% / 30% / 30%) | R$ 3.660,42 · R$ 2.745,32 · R$ 2.745,32 |

O imposto é calculado como `preço = líquido ÷ (1 − 6%)`. Somar 6% sobre o custo daria um valor menor, e o profissional pagaria parte do imposto do próprio bolso.

Na divisão das parcelas, 40% de R$ 9.151,06 dá R$ 3.660,424 e cada 30% dá R$ 2.745,318. Arredondar cada parte separadamente perderia centavos. Por isso a sobra vai para as parcelas com maior parte fracionária.

## Como executar e testar

```powershell
npm test         # 38 testes
npm start        # servidor em http://localhost:5199 (módulos ES não carregam via file://)
```

Depois abra `http://localhost:5199/melhorando-repos/prototipo/index.html`. Com `?demo` no fim do endereço, o protótipo já abre com carrinho, cupom e um pedido em andamento.
