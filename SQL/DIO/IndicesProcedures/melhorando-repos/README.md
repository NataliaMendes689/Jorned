# Índices e procedures — `melhorando-repos`

A [primeira entrega](../DesafioIndicesProcedures/) medida e endurecida em MySQL 8.4. Os índices têm o efeito comprovado por `EXPLAIN` antes e depois, e as procedures validam a entrada, rodam em transação e informam quantas linhas leram ou alteraram.

| Arquivo | Conteúdo |
|---|---|
| [`sql/01_company_esquema.sql`](sql/01_company_esquema.sql) | Banco `company_otimizada`, o mesmo esquema COMPANY, sem índices extras |
| [`sql/02_company_dados.sql`](sql/02_company_dados.sql) | Os mesmos dados fictícios da primeira entrega |
| [`sql/03_company_indices.sql`](sql/03_company_indices.sql) | Os 2 índices e o `ANALYZE TABLE` |
| [`sql/04_company_consultas.sql`](sql/04_company_consultas.sql) | 5 consultas nomeadas (`-- @name:`): as 3 do desafio e 2 com filtro |
| [`sql/05_universidade.sql`](sql/05_universidade.sql) | Banco `universidade_segura` e `sp_gerenciar_aluno` |
| [`sql/06_ecommerce.sql`](sql/06_ecommerce.sql) | Banco `ecommerce_seguro` (produto, pedido, item) e `sp_gerenciar_produto` |
| [`sql/07_chamadas.sql`](sql/07_chamadas.sql) | Uma chamada por ação em cada procedure, com `@linhas` |
| [`tests/`](tests/) | 64 testes pytest (PyMySQL) contra um MySQL real |
| [`docker-compose.yml`](docker-compose.yml) | MySQL 8.4 na porta `MYSQL_PORT` (padrão 53308) |

## Consultas

- **`departamento_mais_pessoas`**: usa `RANK() OVER` em vez de `LIMIT 1`, assim um empate mostra todos os departamentos empatados. Há um teste só para esse caso.
- **`departamentos_por_cidade`**: uma linha por cidade, com a contagem e os nomes em `GROUP_CONCAT`.
- **`empregados_por_departamento`**: usa `LEFT JOIN`, então o departamento Inovação aparece mesmo sem nenhum empregado.
- **`departamentos_na_cidade`** e **`empregados_do_departamento`**: são as buscas pontuais do dia a dia (uma cidade, um departamento). É nelas que o índice mais aparece no plano.

## Índices e planos de execução

Os dois índices são os mesmos da primeira entrega, e a justificativa de cada um está no [README de lá](../DesafioIndicesProcedures/README.md#os-índices-criados). Os planos abaixo foram medidos com `EXPLAIN` depois de `ANALYZE TABLE`:

| Consulta | Antes: `key` / `Extra` | Depois: `type` / `key` / `Extra` |
|---|---|---|
| Empregados do departamento 5, por nome | `fk_employee_department` / `Using filesort` | `ref` / `idx_employee_dno_nome` / `Using index` |
| Departamentos em Recife | `PRIMARY` com `type = index` (varre a PK) / `Using where; Using index` | `ref` / `idx_dept_locations_cidade` / `Using index` |
| Contagem por departamento (pergunta 1) | — | `index` / `idx_employee_dno_nome` / `Using index` |

```text
EXPLAIN SELECT e.fname, e.lname FROM employee e WHERE e.dno = 5 ORDER BY e.fname, e.lname;
antes:  | e | ref | fk_employee_department | 4 | const | 5 | Using filesort |
depois: | e | ref | idx_employee_dno_nome  | 4 | const | 5 | Using index    |

EXPLAIN ANALYZE (pergunta 1):
-> Covering index scan on e using idx_employee_dno_nome  (cost=1.45 rows=12) (actual time=... rows=12 loops=1)
```

Com os dados de exemplo, a diferença de tempo é pequena. O que importa é o tipo de acesso: o `filesort` some, a varredura da PK vira `ref` e a leitura fica só no índice. Com volume real, é isso que separa milissegundos de segundos.

Os testes em [`tests/test_indices.py`](tests/test_indices.py) conferem:

- O plano antes e depois de cada índice, na mesma conexão.
- O `EXPLAIN ANALYZE` mostrando *Covering index scan*.
- Os dois índices como `BTREE`, e um índice pedido com `USING HASH` também gravado como `BTREE`, o que prova o comportamento do InnoDB.
- O índice automático da FK descartado quando `idx_employee_dno_nome` é criado. O MySQL também passa a recusar `DROP INDEX` nele, porque a FK depende dele.
- **Nenhum índice redundante:** em nenhuma das 6 tabelas um índice é prefixo à esquerda de outro.

## Procedures

| Recurso | Como foi feito |
|---|---|
| Variável de controle | `p_acao`: 1 select, 2 update, 3 delete, 4 insert. `sp_gerenciar_aluno` usa `CASE`, `sp_gerenciar_produto` usa `IF ... ELSEIF` |
| Ação inválida | `NULL`, 0, 5 etc. são recusados com `SIGNAL SQLSTATE '45000'` |
| Validação | Registro inexistente no update/delete, nome vazio, e-mail fora do padrão (`REGEXP`), curso inexistente, valor ≤ 0, estoque negativo |
| Integridade | Produto que está em algum pedido não é removido (`produto presente em pedidos`). E-mail e nome de produto duplicados caem no `UNIQUE` |
| Transação | `START TRANSACTION ... COMMIT`, e um `EXIT HANDLER FOR SQLEXCEPTION` faz `ROLLBACK` e `RESIGNAL`, então o erro chega ao cliente com a mensagem original |
| Retorno | `OUT p_linhas`: linhas listadas no select ou afetadas nas demais ações |
| Normalização | `TRIM` no nome, `LOWER` no e-mail |

As mensagens começam pelo nome da procedure (`sp_gerenciar_produto: produto não encontrado`), assim o teste confere qual validação recusou a chamada.

## Testes

Cada teste recria os bancos do zero. Os scripts usam `DELIMITER`, que o PyMySQL não entende; o módulo [`tests/sqlscript.py`](tests/sqlscript.py) divide os comandos e separa as consultas nomeadas.

| Arquivo | Testes | O que verifica |
|---|---|---|
| `test_procedures.py` | 31 | Cada ação das duas procedures, cada erro (a tabela fica intacta depois dele), rollback de erro no meio da transação e o `07_chamadas.sql` |
| `test_indices.py` | 9 | Planos antes e depois, `EXPLAIN ANALYZE`, tipo BTREE, HASH virando BTREE, índice da FK substituído e ausência de redundância |
| `test_consultas.py` | 8 | Resposta exata das 5 consultas, empate no maior departamento e a pergunta escrita antes de cada consulta |
| `test_primeira_entrega.py` | 8 | Os scripts da primeira entrega carregam, as 3 perguntas respondem, os índices são BTREE, cada procedure vem depois do `USE` e tem uma chamada por ação |
| `test_sqlscript.py` | 7 | Leitor de scripts (`DELIMITER`, comentários, consultas nomeadas) |
| `test_catalogo.py` | 1 | Gate: lê `information_schema` e exige um teste marcado com `@pytest.mark.cobre` para cada índice `idx_*` e para as 5 ações (`select`, `update`, `delete`, `insert`, `invalida`) de cada procedure |

- **Resultado:** 64 testes passando.
- **Cobertura Python:** 100% de linhas e de branches (`--cov-branch --cov-fail-under=100` no [`pytest.ini`](pytest.ini)).
- **Cobertura do banco:** os 2 índices e as 10 ações das 2 procedures têm teste.

## Como usar

```bash
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest                   # 64 testes + gate de cobertura
docker compose down -v
```

- A porta padrão é 53308. Se ela estiver reservada na máquina (acontece no Windows com Hyper-V), use outra: `MYSQL_PORT=53280 docker compose up -d --wait` e rode o pytest com a mesma variável.
- Para explorar à mão, conecte em `127.0.0.1:53308` (usuário `root`, senha `indices`) e rode os scripts em ordem.
