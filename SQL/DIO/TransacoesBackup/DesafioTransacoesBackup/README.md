# Transações, backup e recovery — primeira entrega

Scripts MySQL 8.4 para rodar em ordem, do `01` ao `05`, e scripts bash de backup e restauração:

| Arquivo | Conteúdo |
|---|---|
| [`01_ecommerce_esquema.sql`](01_ecommerce_esquema.sql) | Banco `ecommerce`: `cliente`, `produto` (estoque com `CHECK >= 0`), `pedido`, `item_pedido` |
| [`02_ecommerce_dados.sql`](02_ecommerce_dados.sql) | 3 clientes e 3 produtos fictícios |
| [`03_transacao_manual.sql`](03_transacao_manual.sql) | Parte 1: transação com `COMMIT` e outra com `ROLLBACK`, sem procedure |
| [`04_procedure_transacao.sql`](04_procedure_transacao.sql) | Parte 2: `sp_finalizar_pedido` com `EXIT HANDLER`, `ROLLBACK` e `SAVEPOINT`, e três chamadas de exemplo |
| [`05_fidelidade.sql`](05_fidelidade.sql) | Segundo banco, `fidelidade`, com gatilho, procedure e evento |
| [`backup.sh`](backup.sh) | Parte 3: `mysqldump` dentro do container |
| [`restore.sh`](restore.sh) | Parte 3: restauração e conferência |
| [`backup/ecommerce.sql`](backup/ecommerce.sql) | Dump só do `ecommerce`, sem `CREATE DATABASE`, para restaurar com outro nome |
| [`backup/ecommerce_fidelidade.sql`](backup/ecommerce_fidelidade.sql) | Dump dos dois bancos (`--databases`) |

## Parte 1: transação manual

Com `SET autocommit = 0`, cada comando fica pendente até o `COMMIT`. O primeiro bloco trava a linha do produto (`FOR UPDATE`), cria o pedido, o item e baixa 2 canecas. O segundo cria um pedido e baixa uma luminária, mas termina em `ROLLBACK`: o pedido some e o estoque volta.

## Parte 2: transação na procedure

`sp_finalizar_pedido` cria um pedido com dois itens:

| Chamada | Resultado |
|---|---|
| Cliente 3, 1 caderno e 1 luminária | `ok` |
| Cliente 2, 1 caneca e 5 luminárias | `parcial: segundo item desfeito`: o estoque ficaria negativo, o `CHECK` falha e o handler interno faz `ROLLBACK TO SAVEPOINT segundo_item`; o pedido fica só com a caneca |
| Cliente 99, que não existe | `erro: rollback total`: a FK falha e o handler externo faz `ROLLBACK` |

## Parte 3: backup e recovery

`backup.sh` roda o `mysqldump` dentro do container com `--single-transaction` (cópia consistente sem travar as tabelas InnoDB), `--routines`, `--triggers` e `--events`. O `--skip-dump-date` deixa o arquivo igual entre execuções com os mesmos dados.

`restore.sh` cria `ecommerce_restaurado` a partir de `backup/ecommerce.sql`, recarrega os dois bancos a partir de `backup/ecommerce_fidelidade.sql` e mostra lado a lado as contagens e as procedures, gatilhos e eventos restaurados.
