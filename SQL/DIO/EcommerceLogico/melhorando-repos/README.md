# E-commerce lógico — `melhorando-repos`

O [esquema da primeira entrega](../DesafioEcommerceLogico/) endurecido em MySQL 8.4. A ideia é que nenhuma regra do desafio dependa da aplicação lembrar de conferir: o banco recusa o dado inválido e mantém os valores derivados sozinho.

| Arquivo | Conteúdo |
|---|---|
| [`sql/01_esquema.sql`](sql/01_esquema.sql) | Banco `ecommerce_seguro`: 16 tabelas, 15 `CHECK`, 25 triggers, 1 função, 1 procedure, 3 views e 4 índices extras |
| [`sql/02_dados.sql`](sql/02_dados.sql) | Os mesmos dados fictícios da primeira entrega, inseridos pelo caminho que as regras permitem |
| [`sql/03_consultas.sql`](sql/03_consultas.sql) | 15 consultas nomeadas (`-- @name:`), com CTE e window functions |
| [`tests/`](tests/) | 97 testes pytest (PyMySQL) contra um MySQL real |
| [`docker-compose.yml`](docker-compose.yml) | MySQL 8.4 na porta 53306 |

## Como cada regra é garantida

| Regra | Mecanismo no MySQL |
|---|---|
| Conta PF **ou** PJ | FK composta `(id_cliente, tipo)` + `CHECK` do tipo em cada especialização. O tipo do cliente não muda depois de especializado (a FK bloqueia) |
| Todo comprador tem cadastro completo | `trg_pedido_bi` recusa pedido de cliente sem linha em `cliente_pf` ou `cliente_pj`. O MySQL não tem constraint adiada, então a regra fica no primeiro uso do cliente. Depois do primeiro pedido, o cadastro PF/PJ não é apagado nem trocado de cliente (`trg_cliente_pf_bd`, `trg_cliente_pj_bd` e os triggers de alteração) |
| CPF e CNPJ reais | Função `documento_valido` (módulo 11) chamada por triggers de inclusão e alteração em clientes, fornecedores e vendedores. Recusa dígito errado, letras, tamanho errado e dígitos repetidos |
| Várias formas de pagamento | `forma_pagamento` N:1 cliente. `CHECK`: final do cartão só para cartão, com 4 dígitos |
| Só pagar com forma própria | `pagamento_pedido` tem `id_cliente` copiado do pedido por trigger e duas FKs compostas: `(id_pedido, id_cliente)` e `(id_forma_pagamento, id_cliente)` |
| Total consistente | `subtotal` recalculado dos itens por trigger (valor manual é ignorado); `total` é coluna gerada `subtotal + frete` |
| Preço da venda | O item copia o preço do catálogo; reajustes posteriores não mudam pedidos emitidos |
| Pagamento confere | A soma das partes nunca passa do total, nem quando um item sai ou o frete baixa depois do pagamento parcial (`trg_pedido_bu`); o pedido só vira `PAGO` com pagamento exato; pagamento é imutável |
| Pedido fechado congela | Com o pedido `PAGO` ou `CANCELADO`, itens, frete, status e pagamentos não mudam |
| Entrega | Só para pedido pago, sempre começando em `AGUARDANDO_ENVIO`. Transições: `AGUARDANDO_ENVIO → ENVIADO → EM_TRANSITO → ENTREGUE`, com `DEVOLVIDO` depois do envio |
| Código de rastreio | Obrigatório a partir do envio, formato `BR123456789SP` (maiúsculas), `UNIQUE` e imutável |
| Histórico | Cada mudança de status da entrega vira uma linha em `entrega_evento` |
| Estoque não negativo | `CHECK (quantidade >= 0)` em `produto_estoque` |

As mensagens dos triggers começam pelo nome do trigger (`trg_pedido_bu: pagamento diferente do total`). Assim o teste confere **qual** regra recusou, não só que deu erro.

## Views

- **`vw_cliente`**: PF e PJ numa visão só, com nome e documento.
- **`vw_pedido_resumo`**: total, valor pago, saldo e situação da entrega de cada pedido.
- **`vw_estoque_produto`**: estoque somado por produto, com o número de fornecedores e de vendedores.

## Consultas com CTE e window functions

| Consulta | Técnica |
|---|---|
| `ranking_clientes` | CTE + `RANK() OVER` + percentual com `SUM() OVER ()` |
| `faturamento_acumulado` | `SUM() OVER (ORDER BY)` e `LAG()` para os dias entre vendas |
| `participacao_categoria` | Duas CTEs; o filtro de 5% é aplicado sobre o resultado da window function |
| `ultimo_pedido_por_cliente` | `ROW_NUMBER() OVER (PARTITION BY ...)` |

As perguntas do enunciado também estão lá: `pedidos_por_cliente`, `vendedor_tambem_fornecedor`, `produtos_fornecedores_estoques` e `fornecedores_e_produtos`.

## Índices e planos de execução

Além dos índices das PKs, `UNIQUE` e FKs, o esquema cria quatro índices pensados para consultas reais. Planos medidos com `EXPLAIN` depois de `ANALYZE TABLE`, com os dados de exemplo:

| Índice | Consulta atendida | `type` | `key` | `Extra` |
|---|---|---|---|---|
| `ix_entrega_status (status)` | entregas em andamento | `range` | `ix_entrega_status` | `Using index condition; Using filesort` |
| `ix_pedido_status_data (status, criado_em)` | faturamento pago em ordem de data | `ref` | `ix_pedido_status_data` | `Using index condition; Using filesort` |
| `ix_produto_categoria_valor (categoria, valor)` | produtos de uma categoria por preço | `ref` | `ix_produto_categoria_valor` | `Backward index scan` |
| `ix_pedido_cliente_data (id_cliente, criado_em)` | histórico de pedidos de um cliente | `ref` | `ix_pedido_cliente_data` | `Backward index scan; Using index` |

Por que cada um:

- **`ix_pedido_status_data`**: o filtro por status vira busca `ref` no índice, sem ler os pedidos de outros status.
  - Numa listagem simples (`SELECT id_pedido, criado_em ... WHERE status = 'PAGO' ORDER BY criado_em`) a ordem também sai do índice: `Using where; Using index`, sem `filesort`.
  - Em `faturamento_acumulado` o `filesort` aparece mesmo assim, porque o MySQL ordena a entrada das window functions à parte.
- **`ix_produto_categoria_valor`**: a vitrine por categoria já sai ordenada por preço (leitura do índice de trás para frente).
- **`ix_pedido_cliente_data`**: também serve à FK de `pedido.id_cliente`, então não há índice duplicado. O histórico do cliente é lido só do índice (`Using index`).
- **`ix_entrega_status`**: a fila de expedição consulta poucas entregas abertas entre muitas finalizadas.

Exemplo do plano de `ix_pedido_cliente_data`:

```text
EXPLAIN SELECT id_pedido FROM pedido WHERE id_cliente = 1 ORDER BY criado_em DESC;
| id | select_type | table  | type | possible_keys          | key                    | key_len | ref   | rows | Extra                            |
|  1 | SIMPLE      | pedido | ref  | ix_pedido_cliente_data | ix_pedido_cliente_data | 4       | const |    2 | Backward index scan; Using index |
```

Os testes `test_consulta_usa_o_indice` e `test_historico_do_cliente_usa_indice_composto` rodam esses `EXPLAIN` e falham se o otimizador deixar de usar o índice.

## Testes

Cada teste recria o banco do zero (`01_esquema.sql` + `02_dados.sql`). Os scripts usam `DELIMITER`, que o PyMySQL não entende; o módulo [`tests/sqlscript.py`](tests/sqlscript.py) divide os comandos e separa as consultas nomeadas.

| Arquivo | Testes | O que verifica |
|---|---|---|
| `test_regras.py` | 52 | Tenta violar cada regra e confere a constraint ou o trigger que recusou |
| `test_consultas.py` | 22 | Resposta exata de cada uma das 15 consultas, views e planos com índice |
| `test_primeira_entrega.py` | 15 | Os scripts da primeira entrega carregam no MySQL, as 14 consultas rodam e respondem às perguntas do enunciado |
| `test_sqlscript.py` | 7 | Leitor de scripts (`DELIMITER`, comentários, consultas nomeadas) |
| `test_catalogo.py` | 1 | Gate de regras: lê `information_schema` e exige um teste marcado com `@pytest.mark.regra` para cada `CHECK` e cada trigger |

- **Resultado:** 97 testes passando.
- **Cobertura Python:** 100% de linhas e de branches (`--cov-branch --cov-fail-under=100` no [`pytest.ini`](pytest.ini)).
- **Cobertura de regras:** as 15 `CHECK` e os 25 triggers do banco têm teste.

## Como usar

```bash
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest                   # 97 testes + gate de cobertura
docker compose down -v
```

- A porta padrão é 53306. Se ela estiver reservada na máquina (acontece no Windows com Hyper-V), use outra: `MYSQL_PORT=53406 docker compose up -d --wait` e rode o pytest com a mesma variável.
- Para explorar à mão, conecte em `127.0.0.1:53306` (usuário `root`, senha `ecommerce`) e rode os três scripts em ordem.
