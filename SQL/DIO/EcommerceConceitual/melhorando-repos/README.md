# E-commerce — `melhorando-repos`

O [esquema conceitual](../DesafioEcommerce/) implementado em PostgreSQL 17. A ideia é que nenhuma regra do desafio dependa da aplicação lembrar de conferir: o banco recusa o dado inválido.

| Script | Conteúdo |
|---|---|
| [`sql/01_esquema.sql`](sql/01_esquema.sql) | Tabelas, restrições, triggers e a view `pedido_resumo` |
| [`sql/02_dados.sql`](sql/02_dados.sql) | Dados sintéticos: 2 clientes PF, 1 PJ, pedido com pagamento dividido e entrega rastreada |
| [`sql/03_consultas.sql`](sql/03_consultas.sql) | Consultas de negócio nomeadas, também usadas pelos testes |

## Como cada regra é garantida

| Regra | Mecanismo no PostgreSQL |
|---|---|
| Conta PF **ou** PJ | `cliente(tipo)` com `UNIQUE (id_cliente, tipo)`; `cliente_pf.tipo` só aceita `'PF'` e `cliente_pj.tipo` só `'PJ'`, ambos com FK composta para `(id_cliente, tipo)`. Um cliente PF não consegue ter uma linha em `cliente_pj` |
| Todo cliente é PF ou PJ | Constraint trigger `DEFERRABLE INITIALLY DEFERRED`: cliente e especialização entram na mesma transação, e o `COMMIT` falha se faltar a especialização |
| CPF e CNPJ reais | Função `documento_valido` com os dígitos verificadores (módulo 11), usada em clientes, fornecedores e vendedores |
| Várias formas de pagamento | `forma_pagamento` N:1 cliente; `pagamento_pedido` divide o pedido entre formas |
| Só pagar com forma própria | FKs compostas `(id_pedido, id_cliente)` e `(id_forma_pagamento, id_cliente)` na mesma linha de `pagamento_pedido` |
| Pedido pago confere | Constraint trigger adiada: `status = 'PAGO'` exige soma das partes igual a itens + frete |
| Status da entrega | `ENUM status_entrega` e trigger de transição: `AGUARDANDO_ENVIO → ENVIADO → EM_TRANSITO → ENTREGUE`, com `DEVOLVIDO` possível depois do envio |
| Código de rastreio | Obrigatório fora de `AGUARDANDO_ENVIO`, formato `BR123456789SP`, `UNIQUE` e imutável depois de definido |
| Histórico da entrega | Trigger grava cada mudança de status em `entrega_evento` |

## Como usar

```powershell
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest -q tests          # 26 testes contra o PostgreSQL do compose
docker compose down -v
```

Cada teste recria o esquema e os dados do zero. Para explorar à mão, rode os três scripts em ordem num `psql` conectado em `localhost:55432` (usuário, senha e banco `ecommerce`).
