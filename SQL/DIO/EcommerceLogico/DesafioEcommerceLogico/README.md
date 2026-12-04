# Projeto lógico do e-commerce — primeira entrega

Esquema lógico em MySQL 8 do e-commerce refinado no [desafio conceitual](../../EcommerceConceitual/). As entidades e os três refinamentos são os mesmos; aqui eles viram tabelas, chaves e constraints.

| Script | Conteúdo |
|---|---|
| [`01_esquema.sql`](01_esquema.sql) | `CREATE DATABASE ecommerce`, 15 tabelas com PKs, FKs, `UNIQUE`, 13 `CHECK` e `ENUM` |
| [`02_dados.sql`](02_dados.sql) | Dados fictícios: 6 clientes (4 PF, 2 PJ), 8 produtos, 3 estoques, 3 fornecedores, 3 vendedores, 8 pedidos e 5 entregas |
| [`03_consultas.sql`](03_consultas.sql) | 14 consultas, cada uma precedida da pergunta que responde |

## Descrição do projeto lógico

### Tabelas e chaves

- **`cliente`**: superclasse. PK `id_cliente`, `tipo ENUM('PF','PJ')` como discriminador, `email` único.
- **`cliente_pf`** e **`cliente_pj`**: especializações. PK `id_cliente`, que também é FK para `cliente`. CPF e CNPJ únicos.
- **`forma_pagamento`**: PK própria, FK `id_cliente`. `tipo ENUM('CARTAO','PIX','BOLETO')`.
- **`pedido`**: FK `id_cliente`, `status ENUM`, `frete` não negativo, `criado_em`.
- **`produto_pedido`**: tabela associativa N:N com PK composta `(id_pedido, id_produto)`, quantidade e preço da venda.
- **`pagamento_pedido`**: tabela associativa N:N pedido × forma de pagamento, com PK composta e o valor de cada parte.
- **`entrega`**: FK `id_pedido` com `UNIQUE` (1:1), `status ENUM` e `codigo_rastreio` único.
- **`produto`**, **`estoque`**, **`fornecedor`**, **`vendedor_terceiro`**: entidades do modelo base.
- **`produto_estoque`**, **`produto_fornecedor`**, **`produto_vendedor`**: associativas N:N com PK composta e quantidade positiva (no estoque, não negativa).

### Como cada refinamento do EER foi mapeado

- **Cliente PF ou PJ (especialização disjunta).**
  - Uma tabela por subclasse, com a PK herdada da superclasse.
  - Cada subclasse guarda também o `tipo`, travado por `CHECK (tipo = 'PF')` ou `CHECK (tipo = 'PJ')`.
  - A FK é composta: `(id_cliente, tipo)` → `cliente (id_cliente, tipo)`. Um cliente PF não tem como ganhar linha em `cliente_pj`, porque o par `(id, 'PJ')` não existe.
- **Mais de uma forma de pagamento (atributo multivalorado).**
  - Virou a tabela `forma_pagamento`, N:1 com o cliente.
  - O `CHECK ck_forma_pagamento_cartao` exige o final do cartão só quando o tipo é cartão.
  - `pagamento_pedido` permite dividir um pedido entre várias formas.
- **Entrega com status e código de rastreio.**
  - Tabela própria, 1:1 com o pedido (`UNIQUE id_pedido`).
  - `status` é `ENUM` com o ciclo `AGUARDANDO_ENVIO`, `ENVIADO`, `EM_TRANSITO`, `ENTREGUE`, `DEVOLVIDO`.
  - O `CHECK ck_entrega_rastreio` exige o código a partir do envio; o `UNIQUE` impede dois pacotes com o mesmo código.

### Diagrama

```mermaid
erDiagram
    CLIENTE ||--o| CLIENTE_PF : "é (tipo = PF)"
    CLIENTE ||--o| CLIENTE_PJ : "é (tipo = PJ)"
    CLIENTE ||--o{ FORMA_PAGAMENTO : cadastra
    CLIENTE ||--o{ PEDIDO : faz
    PEDIDO ||--o{ PAGAMENTO_PEDIDO : "é pago por"
    FORMA_PAGAMENTO ||--o{ PAGAMENTO_PEDIDO : "usada em"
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
        enum tipo "PF ou PJ"
        varchar email UK
        varchar endereco
    }
    CLIENTE_PF {
        int id_cliente PK, FK
        enum tipo "CHECK = PF"
        varchar nome
        char cpf UK
        date data_nascimento
    }
    CLIENTE_PJ {
        int id_cliente PK, FK
        enum tipo "CHECK = PJ"
        varchar razao_social
        char cnpj UK
    }
    FORMA_PAGAMENTO {
        int id_forma_pagamento PK
        int id_cliente FK
        enum tipo "CARTAO, PIX, BOLETO"
        varchar apelido
        char final_cartao "só para cartão"
    }
    PEDIDO {
        int id_pedido PK
        int id_cliente FK
        enum status
        varchar descricao
        decimal frete
        datetime criado_em
    }
    PAGAMENTO_PEDIDO {
        int id_pedido PK, FK
        int id_forma_pagamento PK, FK
        decimal valor
    }
    ENTREGA {
        int id_entrega PK
        int id_pedido FK, UK
        enum status
        varchar codigo_rastreio UK
        datetime atualizado_em
    }
    PRODUTO {
        int id_produto PK
        varchar nome
        varchar categoria
        varchar descricao
        decimal valor
    }
    PRODUTO_PEDIDO {
        int id_pedido PK, FK
        int id_produto PK, FK
        int quantidade
        decimal preco_unitario
    }
    ESTOQUE {
        int id_estoque PK
        varchar local UK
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
        varchar documento UK "CPF ou CNPJ"
        varchar local
    }
    PRODUTO_VENDEDOR {
        int id_vendedor PK, FK
        int id_produto PK, FK
        int quantidade
    }
```

## Perguntas respondidas pelas consultas

| Consulta | Pergunta | Cláusulas |
|---|---|---|
| `catalogo` | Quais produtos a loja vende e por quanto? | `SELECT` simples |
| `produtos_baratos_eletronicos` | Quais eletrônicos custam menos de R$ 150? | `WHERE` |
| `produtos_por_preco` | Qual o ranking do mais caro ao mais barato? | `ORDER BY` |
| `total_dos_pedidos` | Quanto vale cada pedido e quanto falta pagar? | atributos derivados, `JOIN`, subconsulta |
| `pedidos_por_cliente` | Quantos pedidos foram feitos por cada cliente? | `LEFT JOIN`, `GROUP BY` |
| `vendedor_tambem_fornecedor` | Algum vendedor também é fornecedor? | `JOIN` por CNPJ |
| `produtos_fornecedores_estoques` | Qual a relação de produtos, fornecedores e estoques? | `JOIN` de cinco tabelas |
| `fornecedores_e_produtos` | Qual a relação de nomes dos fornecedores e dos produtos? | `JOIN`, `GROUP_CONCAT` |
| `clientes_recorrentes` | Quem fez mais de um pedido? | `HAVING` |
| `faturamento_por_categoria` | Que categorias faturaram mais de R$ 300? | `WHERE` + `HAVING` |
| `pagamentos_divididos` | Que pedidos usaram mais de uma forma de pagamento? | `HAVING` |
| `rastreio_das_entregas` | Em que situação está cada entrega? | `CASE` derivado |
| `estoque_por_produto` | Quais produtos precisam de reposição? | `LEFT JOIN`, `CASE` |
| `produtos_sem_fornecedor` | Que produtos dependem só de vendedores terceiros? | `NOT EXISTS` |

Algumas respostas com os dados de exemplo:

- **Pedidos por cliente:** Ana, Bruno e a Gráfica fizeram 2; Carla e a Papelaria, 1; Diego, nenhum.
- **Vendedor que é fornecedor:** a "Ponto Fino Loja Virtual" tem o mesmo CNPJ da "Têxtil Ponto Fino Ltda". Por isso a junção é pelo documento, não pelo nome.
- **Pagamento dividido:** o pedido 1 foi pago com cartão + Pix (R$ 289,80).

## Como rodar

```bash
docker run -d --name ecommerce-mysql -e MYSQL_ROOT_PASSWORD=ecommerce mysql:8.4
until docker exec ecommerce-mysql mysqladmin ping -h 127.0.0.1 -uroot -pecommerce --silent; do sleep 2; done
cat 01_esquema.sql 02_dados.sql 03_consultas.sql | docker exec -i ecommerce-mysql mysql -uroot -pecommerce --default-character-set=utf8mb4 -t
docker rm -f ecommerce-mysql
```

Também dá para abrir os três arquivos no MySQL Workbench e executar na ordem.
