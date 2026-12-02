# Briefing — App de pedidos da Fornada Pizzaria

> Cliente, números e cenário são fictícios, criados para o exercício.

## O cliente

A **Fornada** é uma pizzaria de bairro com forno a lenha, uma loja e entrega num raio de 5 km. Hoje recebe pedidos por telefone e por mensagem. Nos horários de pico, a linha fica ocupada e os pedidos chegam com erros de sabor, endereço ou troco.

## Problema

- Pedidos por telefone se perdem no pico (sexta e sábado, das 19h às 22h).
- Erros de anotação: sabor trocado, borda esquecida, troco errado.
- O cliente não sabe em que etapa está o pedido e liga para perguntar.
- Os marketplaces de entrega cobram uma comissão alta da pizzaria.

## Objetivos do projeto

| # | Objetivo | Como medir |
|---|---|---|
| 1 | Pedido completo em até 2 minutos para quem já conhece o cardápio | Tempo médio da tarefa no teste de usabilidade |
| 2 | Reduzir erros de pedido | Pedidos com reclamação de item errado por semana |
| 3 | Diminuir ligações de "cadê meu pedido?" | Ligações por pedido depois do lançamento |
| 4 | Aumentar o ticket médio com borda e bebida | Ticket médio no app contra o do telefone |

## Público

- **Principal:** moradores do bairro de 25 a 45 anos, que pedem de 2 a 4 vezes por mês, quase sempre pelo celular e com pressa.
- **Secundário:** famílias com pessoas mais velhas, que pedem para várias pessoas e valorizam letras grandes e um caminho simples.

## Escopo

Dentro: cardápio, personalização da pizza (tamanho, borda, meio a meio), carrinho, cupom, checkout com endereço e pagamento, acompanhamento do pedido e histórico.

Fora: cadastro de entregadores, painel da cozinha, programa de fidelidade e desenvolvimento do app. O projeto entrega o design.

## Requisitos e restrições

- Mobile first, para celulares a partir de 360 px de largura.
- Contraste mínimo AA da WCAG 2.2 e áreas de toque de pelo menos 44 px.
- Pagamento por Pix, cartão na entrega ou dinheiro com troco.
- Pedido mínimo de R$ 30,00 e entrega grátis acima de R$ 80,00, regras da casa.
- A identidade deve lembrar o forno a lenha: cores quentes e tipografia simples.

## Análise do briefing

### Matriz CSD

| Certezas | Suposições | Dúvidas |
|---|---|---|
| O pico é sexta e sábado à noite | O cliente prefere Pix | Quantos clientes aceitariam baixar um app em vez de pedir pela web? |
| Erros vêm de anotação manual | Meio a meio é muito pedido | Qual regra de preço do meio a meio o cliente espera? |
| A comissão dos marketplaces pesa na margem | Acompanhar o pedido reduz ligações | O raio de entrega precisa de taxa variável? |

### SWOT

| Forças | Fraquezas |
|---|---|
| Forno a lenha e clientela fiel do bairro | Nenhum canal digital próprio |
| Cardápio curto, fácil de navegar | Equipe pequena para manter o app |

| Oportunidades | Ameaças |
|---|---|
| Canal próprio sem comissão | Marketplaces com promoções agressivas |
| Pedido repetido com um toque | Clientes acostumados a outros apps |

### Decisões que saem da análise

1. **Fluxo curto:** do cardápio ao pedido confirmado em no máximo 4 telas.
2. **Personalização na mesma tela do produto,** com o preço sempre visível e atualizado.
3. **Status do pedido** com previsão de entrega, para atacar as ligações.
4. **"Pedir de novo"** no histórico, para aproveitar a clientela fiel.
5. **Sugestão de bebida e borda** no produto e no carrinho, sem bloquear o fluxo.
