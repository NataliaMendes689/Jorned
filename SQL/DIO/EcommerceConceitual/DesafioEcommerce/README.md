# Esquema conceitual — primeira entrega

Esquema do e-commerce refinado com os três pontos do desafio. O arquivo [`ecommerce.dbml`](ecommerce.dbml) abre direto no [dbdiagram.io](https://dbdiagram.io) (botão *Import → DBML*). O diagrama abaixo é o mesmo esquema em Mermaid, que o GitHub renderiza.

```mermaid
erDiagram
    CLIENTE ||--o| CLIENTE_PF : "é (se tipo = PF)"
    CLIENTE ||--o| CLIENTE_PJ : "é (se tipo = PJ)"
    CLIENTE ||--o{ FORMA_PAGAMENTO : cadastra
    CLIENTE ||--o{ PEDIDO : faz
    PEDIDO ||--|{ PAGAMENTO_PEDIDO : "é pago por"
    FORMA_PAGAMENTO ||--o{ PAGAMENTO_PEDIDO : usada_em
    PEDIDO ||--o| ENTREGA : gera
    PEDIDO ||--|{ PRODUTO_PEDIDO : contem
    PRODUTO ||--o{ PRODUTO_PEDIDO : "aparece em"
    PRODUTO ||--o{ PRODUTO_ESTOQUE : "fica em"
    ESTOQUE ||--o{ PRODUTO_ESTOQUE : guarda
    FORNECEDOR ||--o{ PRODUTO_FORNECEDOR : disponibiliza
    PRODUTO ||--o{ PRODUTO_FORNECEDOR : "fornecido por"
    VENDEDOR_TERCEIRO ||--o{ PRODUTO_VENDEDOR : vende
    PRODUTO ||--o{ PRODUTO_VENDEDOR : "vendido por"

    CLIENTE {
        int id_cliente PK
        char tipo "PF ou PJ"
        varchar email UK
        varchar endereco
    }
    CLIENTE_PF {
        int id_cliente PK, FK
        varchar nome
        char cpf UK
        date data_nascimento
    }
    CLIENTE_PJ {
        int id_cliente PK, FK
        varchar razao_social
        char cnpj UK
    }
    FORMA_PAGAMENTO {
        int id_forma_pagamento PK
        int id_cliente FK
        varchar tipo "CARTAO, PIX, BOLETO"
        varchar apelido
        char final_cartao
    }
    PEDIDO {
        int id_pedido PK
        int id_cliente FK
        varchar status
        varchar descricao
        decimal frete
        timestamp criado_em
    }
    PAGAMENTO_PEDIDO {
        int id_pedido PK, FK
        int id_forma_pagamento PK, FK
        decimal valor
    }
    ENTREGA {
        int id_entrega PK
        int id_pedido FK, UK
        varchar status
        varchar codigo_rastreio UK
        timestamp atualizado_em
    }
    PRODUTO {
        int id_produto PK
        varchar nome
        varchar categoria
        varchar descricao
        decimal valor
    }
    PRODUTO_PEDIDO {
        int id_produto PK, FK
        int id_pedido PK, FK
        int quantidade
        decimal preco_unitario
    }
    ESTOQUE {
        int id_estoque PK
        varchar local
    }
    PRODUTO_ESTOQUE {
        int id_produto PK, FK
        int id_estoque PK, FK
        int quantidade
    }
    FORNECEDOR {
        int id_fornecedor PK
        varchar razao_social
        char cnpj UK
        varchar contato
    }
    PRODUTO_FORNECEDOR {
        int id_fornecedor PK, FK
        int id_produto PK, FK
        int quantidade
    }
    VENDEDOR_TERCEIRO {
        int id_vendedor PK
        varchar razao_social
        varchar documento UK
        varchar local
    }
    PRODUTO_VENDEDOR {
        int id_vendedor PK, FK
        int id_produto PK, FK
        int quantidade
    }
```

## Como cada refinamento foi modelado

- **Cliente PF ou PJ, nunca os dois.** `CLIENTE` guarda o que é comum e um discriminador `tipo`. Os dados próprios ficam em `CLIENTE_PF` (CPF) ou em `CLIENTE_PJ` (CNPJ), especializações 1:0..1 que usam a mesma PK do cliente. A regra é uma especialização **disjunta e total**: todo cliente é exatamente um dos dois.
- **Mais de uma forma de pagamento.** O cliente cadastra N formas em `FORMA_PAGAMENTO`, e um pedido pode ser dividido entre várias delas pela associativa `PAGAMENTO_PEDIDO`, com o valor pago em cada uma.
- **Entrega com status e código de rastreio.** `ENTREGA` é 1:1 com o pedido, com `status` e `codigo_rastreio` único.
