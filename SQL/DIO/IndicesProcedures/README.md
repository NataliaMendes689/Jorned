# Índices e procedures em MySQL — DIO

![Índices e procedures](../../../docs/capas/62-indices-procedures.png)

Resolução do desafio **Criando índices e procedures em Banco de Dados** da DIO. Na Parte 1, o cenário COMPANY (empregados, departamentos e locais) recebe índices escolhidos a partir de três perguntas. Na Parte 2, uma procedure com variável de controle seleciona, atualiza, remove ou insere dados nos cenários de universidade e de e-commerce. Todos os dados são fictícios.

## Desafio proposto

- [x] **Consultas para as três perguntas:** departamento com mais pessoas, departamentos por cidade e relação de empregados por departamento ([`04_company_consultas.sql`](DesafioIndicesProcedures/04_company_consultas.sql)).
- [x] **Índices só onde as consultas precisam**, criados com `CREATE INDEX` e `ALTER TABLE ... ADD INDEX` ([`03_company_indices.sql`](DesafioIndicesProcedures/03_company_indices.sql)).
- [x] **Tipo de índice e motivo**, em comentário no script e no [README da primeira entrega](DesafioIndicesProcedures/README.md).
- [x] **Procedure com variável de controle** (1 select, 2 update, 3 delete, 4 insert) dentro de `CASE` ou `IF`.
- [x] **Procedure e chamadas para universidade e e-commerce**, cada script com `USE <banco>` antes do `CREATE PROCEDURE` ([`05_universidade_procedure.sql`](DesafioIndicesProcedures/05_universidade_procedure.sql) e [`06_ecommerce_procedure.sql`](DesafioIndicesProcedures/06_ecommerce_procedure.sql)).
- [x] **README com a descrição do projeto e os motivos dos índices.**

## Estrutura

- [`DesafioIndicesProcedures/`](DesafioIndicesProcedures/): **primeira entrega.**
  - Esquema COMPANY em MySQL 8.4 com 6 tabelas e dados fictícios (5 departamentos, 12 empregados, 8 locais).
  - 2 índices BTREE: `idx_employee_dno_nome (dno, fname, lname)` e `idx_dept_locations_cidade (dlocation)`. O `department` não precisa de índice novo.
  - `sp_gerenciar_aluno` (com `CASE`) e `sp_gerenciar_produto` (com `IF`), com uma chamada de exemplo para cada ação.
- [`melhorando-repos/`](melhorando-repos/): **a mesma solução medida e endurecida.**
  - `EXPLAIN` e `EXPLAIN ANALYZE` antes e depois dos índices, conferidos por teste. Um teste também recusa índice que seja prefixo à esquerda de outro.
  - Procedures com `SIGNAL SQLSTATE '45000'`, transação com `ROLLBACK` em qualquer erro, recusa de ação inválida e `OUT p_linhas`.
  - **64 testes pytest** contra um MySQL 8.4 real em `docker compose`.
  - Cobertura de 100% do código Python e gate que exige teste para cada índice e para cada ação de cada procedure.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

Primeira entrega, só com Docker:

```bash
docker run -d --name indices-mysql -e MYSQL_ROOT_PASSWORD=indices mysql:8.4
until docker exec indices-mysql mysqladmin ping -h 127.0.0.1 -uroot -pindices --silent; do sleep 2; done
cd DesafioIndicesProcedures
cat 0*.sql | docker exec -i indices-mysql mysql -uroot -pindices --default-character-set=utf8mb4 -t
docker rm -f indices-mysql
```

Versão melhorada, com os testes:

```bash
cd melhorando-repos
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```
