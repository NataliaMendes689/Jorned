# Índices e procedures — primeira entrega

Scripts MySQL 8.4 para rodar em ordem, do `01` ao `06`:

| Script | Conteúdo |
|---|---|
| [`01_company_esquema.sql`](01_company_esquema.sql) | Banco `company`: `department`, `employee`, `dept_locations`, `project`, `works_on` e `dependent` |
| [`02_company_dados.sql`](02_company_dados.sql) | Dados fictícios: 5 departamentos (um sem empregados), 12 empregados, 8 locais, 4 projetos |
| [`03_company_indices.sql`](03_company_indices.sql) | Os 2 índices, com o motivo em comentário, a conferência do tipo e o `EXPLAIN` |
| [`04_company_consultas.sql`](04_company_consultas.sql) | As 3 perguntas do desafio |
| [`05_universidade_procedure.sql`](05_universidade_procedure.sql) | Banco `universidade`, `sp_gerenciar_aluno` (com `CASE`) e as chamadas |
| [`06_ecommerce_procedure.sql`](06_ecommerce_procedure.sql) | Banco `ecommerce`, `sp_gerenciar_produto` (com `IF`) e as chamadas |

## Parte 1: índices

### As perguntas

| Pergunta | Tabelas | Colunas mais acessadas | Resposta com os dados de exemplo |
|---|---|---|---|
| Departamento com maior número de pessoas | `employee`, `department` | `employee.dno` (junção e `GROUP BY`) | Pesquisa, com 5 pessoas |
| Departamentos por cidade | `dept_locations`, `department` | `dept_locations.dlocation` (agrupamento, ordem e filtro) | 4 cidades, 2 departamentos em cada |
| Empregados por departamento | `department`, `employee` | `employee.dno`, depois `fname` e `lname` (ordem) | 12 empregados em 4 departamentos |

### Os índices criados

| Índice | Tipo | Comando | Por quê |
|---|---|---|---|
| `idx_employee_dno_nome (dno, fname, lname)` | BTREE composto | `CREATE INDEX` | `dno` é a coluna mais acessada: liga o empregado ao departamento nas perguntas 1 e 3. Com `fname` e `lname` em seguida, a listagem já sai ordenada por nome. O InnoDB guarda a PK (`ssn`) em todo índice secundário, então as duas consultas leem só o índice (covering), sem abrir a linha. |
| `idx_dept_locations_cidade (dlocation)` | BTREE simples | `ALTER TABLE ... ADD INDEX` | A PK `(dnumber, dlocation)` começa pelo departamento e não ajuda a buscar pela cidade. Como o índice secundário já carrega a PK, `(dlocation)` entrega `(dlocation, dnumber)` em ordem, sem repetir coluna. |

Também ficou de fora o que não precisava:

- **`department` não ganhou índice.** A junção usa a PK `dnumber`, e o nome já tem índice pelo `UNIQUE`. Mais um índice só traria custo de escrita e de espaço.
- **Sem índice duplicado.** A FK `fk_employee_department` exige um índice em `dno`. Quando `idx_employee_dno_nome` é criado, o MySQL descarta o índice automático da FK, porque o novo já começa por `dno`.
- **`project`, `works_on` e `dependent`** não aparecem nas três perguntas, então ficam só com os índices de PK, `UNIQUE` e FKs.

### Por que BTREE e não HASH

O enunciado mostra `CREATE INDEX ... USING HASH`. No InnoDB, o engine padrão do MySQL, esse comando é aceito, mas o índice é criado como BTREE sem aviso: índice HASH explícito só existe no engine `MEMORY`. O *adaptive hash index* do InnoDB é interno e automático, e não dá para criá-lo à mão. O `03_company_indices.sql` termina consultando `information_schema.statistics`, onde os dois índices aparecem como `BTREE`.

O BTREE também é o tipo certo para estas consultas. Ele guarda as chaves em ordem, então atende igualdade, faixa, `ORDER BY` e `GROUP BY`. O HASH só serviria para igualdade exata.

## Parte 2: procedures

As duas procedures recebem os dados do registro e uma **variável de controle**, `p_acao`, que escolhe o que fazer:

| `p_acao` | Ação |
|---|---|
| 1 | `SELECT` (com o id, mostra um registro; com `NULL`, lista todos) |
| 2 | `UPDATE` |
| 3 | `DELETE` |
| 4 | `INSERT` |
| outro valor | devolve a mensagem "Ação inválida" |

- `sp_gerenciar_aluno(p_acao, p_id_aluno, p_nome, p_email, p_id_curso)` usa `CASE`.
- `sp_gerenciar_produto(p_acao, p_id_produto, p_nome, p_categoria, p_valor, p_estoque)` usa `IF ... ELSEIF`.

Cada script cria o banco, faz o `USE` antes do `CREATE PROCEDURE` e termina com uma chamada para cada ação. Na universidade, por exemplo, o script insere a aluna Elisa, muda o curso do Bruno, remove o Davi, lista os alunos e testa uma ação inválida.
