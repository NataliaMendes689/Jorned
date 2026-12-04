# Transações, backup e recovery — `melhorando-repos`

A [primeira entrega](../DesafioTransacoesBackup/) endurecida e testada em MySQL 8.4: as procedures repassam o erro depois do rollback, cada item de um lote tem seu savepoint e os testes usam duas sessões para provar isolamento e atomicidade.

| Arquivo | Conteúdo |
|---|---|
| [`sql/01_loja.sql`](sql/01_loja.sql) | Banco `loja_tx`: tabelas, dados, gatilho de movimento de estoque, 4 procedures e o evento de expiração |
| [`sql/02_fidelidade.sql`](sql/02_fidelidade.sql) | Banco `fidelidade_tx`: transferência de pontos, gatilho de saldo e evento de limpeza |
| [`sql/03_transacao_manual.sql`](sql/03_transacao_manual.sql) | A transação manual da Parte 1 |
| [`tests/`](tests/) | 41 testes pytest (PyMySQL) contra um MySQL real |
| [`docker-compose.yml`](docker-compose.yml) | MySQL 8.4 na porta `MYSQL_PORT` (padrão 53310) |

## Procedures

| Procedure | Transação |
|---|---|
| `sp_baixar_item` | Sem transação própria: trava o produto (`FOR UPDATE`), recusa produto inexistente e estoque insuficiente, baixa o estoque e grava o item |
| `sp_registrar_pedido` | Tudo ou nada: qualquer erro faz `ROLLBACK` e `RESIGNAL`, então quem chamou recebe o erro original |
| `sp_registrar_lote` | Itens em JSON, um `SAVEPOINT` por item. Item com erro volta ao savepoint e os outros seguem. Sem item aceito, `ROLLBACK` total. Os itens são processados em ordem de produto, a mesma ordem de bloqueio para todo lote |
| `sp_expirar_pedidos` | Pedidos abertos há mais de um dia expiram e devolvem o estoque numa transação só. É chamada pelo evento `ev_expirar_pedidos`, de hora em hora |
| `sp_transferir_pontos` | Débito e crédito juntos. Trava as duas contas em ordem crescente de id, então transferências opostas simultâneas só esperam uma pela outra |

## Testes

- `test_transacao_manual.py`: o script da Parte 1, mudança sem `COMMIT` invisível para outra sessão e perdida ao desconectar, e rollback que desfaz também o que o gatilho gravou.
- `test_procedures.py`: todos os ramos. A quantidade negativa passa pela baixa (o estoque subiria) e só falha no `INSERT` do item, o que prova que o rollback desfaz o que já tinha sido feito.
- `test_concorrencia.py`: `FOR UPDATE` impede vender a última unidade duas vezes; sem ele, as duas sessões leem 1 e a venda se perde; ordem oposta de bloqueio gera deadlock (1213) e a vítima é desfeita inteira; 60 transferências opostas em paralelo terminam sem deadlock e sem perder pontos.
- `test_backup.py`: `mysqldump` dos dois bancos, `DROP DATABASE`, restauração e comparação por `CHECKSUM TABLE` e pela lista de procedures, gatilhos e eventos; o dump de um banco restaura com outro nome e a procedure funciona lá.
- `test_primeira_entrega.py`: os scripts da primeira entrega e os dumps versionados em `backup/`.
- `test_catalogo.py`: gate que lê `information_schema` e exige um teste marcado com `cobre` para cada procedure, gatilho e evento.
- `test_sqlscript.py`: o leitor de scripts com `DELIMITER`.

Os testes de backup usam o `mysqldump` e o `mysql` do `PATH` quando existem (como no CI) e, se não existirem, os do container via `docker compose exec`. `MYSQL_CLIENTE=docker` força o container.

```bash
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```
